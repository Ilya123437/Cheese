package server.websocket;

import chess.ChessGame;
import chess.ChessMove;
import com.google.gson.Gson;
import dataaccess.DataAccessException;
import dataaccess.auth.AuthDAO;
import dataaccess.game.GameDAO;
import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsContext;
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
            // get the username or who it is
            String username = getUsername(command.getAuthToken());

            // make a switch statement that handles all
            switch (command.getCommandType()) {
                // for the CONNECT command we run the connect code
                case CONNECT -> handleConnect(ctx, command, username);

                // for the MAKE_MOVE command we run the make move code
                case MAKE_MOVE -> handleMakeMove(ctx, command, username); // need to fix this

                // for the LEAVE command we run the leave function that removes the connection using the SessionManagers remove function
                case LEAVE -> handleLeave();

                // for the RESIGN command we run the onResign function
                case RESIGN -> handleResign();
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
        if (game.isInCheckmate(game.getTeamTurn())) {
            sessions.sendToOne(ctx, new ErrorMessage("Error: the game is over already"));
        }

        // validate that the user can make a move
        // because observers should npt be able to make moves

        // make da move

        // check for check, checkmate, or stalemate
            // with checkmate or stalemate we end the game and send everyone a message
            // with check we just send a message that they're in check
    }

    public void handleLeave() {

    }

    public void handleResign() {

    }


}
