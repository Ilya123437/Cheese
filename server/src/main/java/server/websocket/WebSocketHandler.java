package server.websocket;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dataaccess.DataAccessException;
import dataaccess.auth.AuthDAO;
import dataaccess.game.GameDAO;
import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsMessageContext;
import model.AuthData;
import model.GameData;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

public class WebSocketHandler {
    private final SessionManager sessions = new SessionManager();
    private final AuthDAO authDAO;
    private final GameDAO gameDAO;
    private final Gson gson = new Gson();

    public WebSocketHandler(AuthDAO authDAO, GameDAO gameDAO) {
        this.authDAO = authDAO;
        this.gameDAO = gameDAO;
    }

    public void onConnect(WsConnectContext ctx) {
        ctx.enableAutomaticPings();
    }

    public void onMessage(WsMessageContext ctx) {
        // need to handle a DataAccessException
        try {
            // get the command
            UserGameCommand command = gson.fromJson(ctx.message(), UserGameCommand.class);

            // I can't just type cast the MakeMove command, so I have to deserialize it here
            if (command.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE) {
                command = gson.fromJson(ctx.message(), MakeMoveCommand.class);
            }

            // get the username or who it is
            String username = getUsername(command.getAuthToken());

            // make a switch statement that handles all
            switch (command.getCommandType()) {
                // for the CONNECT command we run the connect code
                case CONNECT -> handleConnect(ctx, command, username);

                // for the MAKE_MOVE command we run the make move code
                case MAKE_MOVE -> handleMakeMove(ctx, (MakeMoveCommand) command, username);

                // for the LEAVE command we run the leave function that removes the connection using the SessionManagers remove function
                case LEAVE -> handleLeave(ctx, command, username);

                // for the RESIGN command we run the onResign function
                case RESIGN -> handleResign(ctx, command, username);
            }
        } catch (Exception error) {
            sessions.sendToOne(ctx, new ErrorMessage(error.getMessage()));
        }
    }

    // makes the onMessage function a little easier to read
    private String getUsername(String authToken) throws DataAccessException {
        AuthData auth = authDAO.getAuth(authToken);
        if (auth == null) {
            throw new DataAccessException("Error: Unauthorized");
        }
        return auth.username();
    }

    public void onClose(WsCloseContext ctx) {
        sessions.removeFromAll(ctx);
    }

    public void handleConnect (WsMessageContext ctx, UserGameCommand command, String username) throws DataAccessException {
        // get the gameID from the command
        GameData gameData = gameDAO.getGame(command.getGameID());

        // check to see if it's there
        if (gameData == null) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: couldn't find the game"));
            return;
        }

        // add it to the sessions
        sessions.add(command.getGameID(), ctx);

        // send a message back saying it worked
        sessions.sendToOne(ctx, new LoadGameMessage(gameData.game()));

        // figure out what color they connected as
        // send a notification to the rest that they joined as a specific color or if they're observing
        if (username.equals(gameData.whiteUsername())) {
            sessions.sendToMany(command.getGameID(), ctx, new NotificationMessage(username + " has joined the game as white"));
        } else if (username.equals(gameData.blackUsername())) {
            sessions.sendToMany(command.getGameID(), ctx, new NotificationMessage(username + " has joined the game as black"));
        } else {
            sessions.sendToMany(command.getGameID(), ctx, new NotificationMessage(username + " has joined the game as an observer"));
        }
    }

    public void handleMakeMove(WsMessageContext ctx, MakeMoveCommand command, String username) throws DataAccessException {
        // get the gameID from the command
        // get the move from the command
        // get the gameData using the gameID
        Integer gameID = command.getGameID();
        ChessMove move = command.getMove();
        GameData gameData = gameDAO.getGame(gameID);

        if (gameData == null) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: couldn't find the game"));
            return;
        }
        // check if the game is there
            // if it's not, then send back an error and stop
        if (gameData.game() == null) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: couldn't find the game"));
            return;
        }

        // get the game from the gameData
        ChessGame game = gameData.game();

        // check to see if the game is finish and no more moves can be played
            // if it is then throw an error and stop
        if (game.getIsGameOver()) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: the game is over already"));
            return;
        }

        // validate that the user can make a move
        // because observers should npt be able to make moves
        ChessGame.TeamColor playerTeamColor = null;
        if (username.equals(gameData.whiteUsername())) {
            playerTeamColor = ChessGame.TeamColor.WHITE;
        } else if (username.equals(gameData.blackUsername())) {
            playerTeamColor = ChessGame.TeamColor.BLACK;
        }

        if (playerTeamColor == null) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: observers can't make moves"));
            return;
        }

        if (game.getTeamTurn() != playerTeamColor) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: it's not your turn"));
            return;
        }

        // make da move
        try {
            game.makeMove(move);
        } catch (InvalidMoveException error) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: that's an invalid move"));
            return;
        }

        // check for check, checkmate, or stalemate
            // with checkmate or stalemate we end the game and send everyone a message
            // with check we just send a message that they're in check
        ChessGame.TeamColor opponentTeamColor = game.getTeamTurn();
        String opponentName = "";
        if (opponentTeamColor == ChessGame.TeamColor.BLACK) {
            opponentName = gameData.blackUsername();
        } else {
            opponentName = gameData.whiteUsername();
        }

        String message = "";
        if (game.isInCheckmate(opponentTeamColor)) {
            message = opponentName + " is in checkmate";
            game.setGameOver(true);
        } else if (game.isInStalemate(opponentTeamColor)) {
            message = "The game is in stalemate";
            game.setGameOver(true);
        } else if (game.isInCheck(opponentTeamColor)) {
            message = opponentName + " is in check";
        }

        // update the database with the new boardstate of the game
        gameDAO.updateGame(gameID, new GameData(gameID, gameData.whiteUsername(), gameData.blackUsername(), gameData.gameName(), game));

        // need to send the updated board to everyone
        sessions.sendToMany(gameID, null, new LoadGameMessage(game));

        // then send a message to the others what move was played
        sessions.sendToMany(gameID, ctx, new NotificationMessage(moveToString(move.getStartPosition(), move.getEndPosition(), username)));

        // and finally if the message string isn't empty then we need to send the message to everyone
        if (!message.isEmpty()) {
            sessions.sendToMany(gameID, null, new NotificationMessage(message));
        }

    }

    private String moveToString(ChessPosition start, ChessPosition end, String username) {
        String cols = "abcdefgh";
        String startSquare = cols.charAt(start.getColumn() - 1) + "" + start.getRow();
        String endSquare = cols.charAt(end.getColumn() - 1) + "" + end.getRow();
        return username + " moved from " + startSquare + " to " + endSquare;
    }

    public void handleLeave(WsMessageContext ctx, UserGameCommand command, String username) throws DataAccessException {
        // game the gameid from the command
        // get the gamedata using the id
        Integer gameID = command.getGameID();
        GameData gameData = gameDAO.getGame(gameID);

        // do the usual check to see if it exists
        if (gameData == null) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: couldn't find the game"));
            return;
        }

        // find out what color the username who called the leave function is
        String whitePlayerName = gameData.whiteUsername();
        String blackPlayerName = gameData.blackUsername();
        if (username.equals(whitePlayerName)) {
            whitePlayerName = null;
        } else if (username.equals(blackPlayerName)) {
            blackPlayerName = null;
        }

        // update the game with null for the person who left
        gameDAO.updateGame(gameID, new GameData(gameID, whitePlayerName, blackPlayerName, gameData.gameName(), gameData.game()));

        // remove their session from the game so they're no longer connected
        sessions.remove(gameID, ctx);

        // let everyone else know
        sessions.sendToMany(gameID, ctx, new NotificationMessage(username + " has left the game."));
    }

    public void handleResign(WsMessageContext ctx, UserGameCommand command, String username) throws DataAccessException{
        // get my usual items and check if the game is there
        Integer gameID = command.getGameID();
        GameData gameData = gameDAO.getGame(gameID);

        if (gameData == null) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: couldn't find the game"));
            return;
        }

        ChessGame game = gameData.game();

        // need to check and make sure the observer doesn't try to resign the game
        if (!(username.equals(gameData.whiteUsername()) || username.equals(gameData.blackUsername()))) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: observer can not resign the game"));
            return;
        }

        // make sure that if the game is already over (one of the players is in checkmate) they can't resign again
        if (game.getIsGameOver()) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: the game is already over so you can't resign"));
            return;
        }

        game.setGameOver(true);
        gameDAO.updateGame(gameID, new GameData(gameID, gameData.whiteUsername(), gameData.blackUsername(), gameData.gameName(), game));
        // let everyone know that the person resigned
        sessions.sendToMany(gameID, null, new NotificationMessage(username + " has resigned"));
    }


}
