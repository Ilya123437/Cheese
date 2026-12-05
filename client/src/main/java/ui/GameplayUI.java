package ui;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import client.ServerFacade;
import client.websocket.ServerMessageObserver;
import model.AuthData;
import model.GameData;
import websocket.messages.ServerMessage;
import java.io.IOException;
import java.util.*;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

public class GameplayUI implements ServerMessageObserver{
    private final ServerFacade facade;
    private final GameData gameData;
    private final AuthData authData;
    private final Scanner scanner;
    private final ChessGame.TeamColor playerColor;
    private volatile ChessGame game;

    public GameplayUI(ServerFacade facade, AuthData authData, GameData gameData, Scanner scanner, ChessGame.TeamColor playerColor) {
        this.facade = facade;
        this.gameData = gameData;
        this.authData = authData;
        this.scanner = scanner;
        this.playerColor = playerColor;
        this.game = gameData.game();

    }

    public void run() throws IOException, InterruptedException, Exception{
        boolean leftTheGame = false;
        try {
            facade.connect(authData.authToken(), gameData.gameID(), this);
        } catch (Exception error) {
            print("Exception caught from the connect command" + error);
            return;
        }

        String commands =
                        "\n- help\n" +
                        "- redraw\n" +
                        "- move\n" +
                        "- resign\n" +
                        "- highlight\n" +
                        "- leave\n";
        print(commands);
        while (!leftTheGame) {
            print("\nYou are now playing. Choose from one of the commands." );
            print(">>> ");
            String input = this.scanner.nextLine();
            try {
                switch (input.toLowerCase(Locale.ROOT)) {
                    case "help" -> print(commands);
                    case "redraw" -> redrawBoard();
                    case "move" -> makeMove();
                    case "resign" -> resign();
                    case "highlight" -> highlight();
                    case "leave" -> {
                        leave();
                        leftTheGame = true;
                    }
                    default -> print("Invalid command");
                }
            } catch (IOException | InterruptedException error) {
                print("A problem occurred with the server try again\n");
            } catch (RuntimeException error) {
                print("Something went wrong try again: RunTimeException from GameplayUI\n" + error);
            }
        }
    }

    public void print(String thingToPrint) {
        System.out.print(thingToPrint);
    }

    public void redrawBoard() {
        print("\n");
        BoardPrinter.drawBoard(this.game.getBoard(), playerColor, new HashSet<>());
    }

    public void makeMove() throws Exception{
        // take in a move from the user somehow
        print("Enter where you want to move from (Ex. e2): ");
        String userInputStart = scanner.nextLine();
        print("Enter where you want to move to (Ex. e4): ");
        String userInputEnd = scanner.nextLine();

        // validate that the user actually put a move in
        if (Objects.equals(userInputStart, "") || Objects.equals(userInputEnd, "")) {
            print("You didn't enter either a start or end position");
            return;
        }

        // turn the move into a ChessPosition class
        ChessPosition start = moveToChessPosition(userInputStart);
        ChessPosition end = moveToChessPosition(userInputEnd);
        if (start == null || end == null) {
            print("\nThe positions you entered were not valid");
            return;
        }

        // if the move is a promotion then we need to prompt the user for what piece they wanna promote to
            // need to save that piece so we can pass it into the chessmove call
        ChessPiece piece = game.getBoard().getPiece(start);
        ChessPiece.PieceType promotionType = null;
        if (piece != null && piece.getPieceType() == ChessPiece.PieceType.PAWN) {
            if ((piece.getTeamColor() == ChessGame.TeamColor.BLACK && end.getRow() == 1) || (piece.getTeamColor() == ChessGame.TeamColor.WHITE && end.getRow() == 8)) {
                print("What piece to promote to (queen, rook, bishop, knight): ");
                String type = scanner.nextLine();
                switch (type) {
                    case "queen" -> promotionType = ChessPiece.PieceType.QUEEN;
                    case "rook" -> promotionType = ChessPiece.PieceType.ROOK;
                    case "bishop" -> promotionType = ChessPiece.PieceType.BISHOP;
                    case "knight" -> promotionType = ChessPiece.PieceType.KNIGHT;
                    default -> {
                        print("Not a piece type, move cancelled\n");
                        return;
                    }
                }
            }
        }
        facade.makeMove(authData.authToken(), gameData.gameID(), new ChessMove(start, end, promotionType));
    }

    public void resign() throws IOException{
        print("Verify your surety in resignation (yes or no): ");
        String answer = scanner.nextLine();
        if (answer.equals("yes")) {
            facade.resign(authData.authToken(), gameData.gameID());
        } else {
            print("Resignation did not go through.");
        }
    }

    public void highlight() {
        // get the piece to highlight
        print("Enter piece to highlight (Ex. e5): ");
        String pos = scanner.nextLine();
        if (pos.isEmpty()) {
            print("You didn't enter a piece");
            return;
        }

        // validate that there's a real piece on at the position
        ChessPosition position = moveToChessPosition(pos);

        if (position == null) {
            print("That is not a valid square or there's not a piece on that position");
            return;
        }

        // get its possible moves
        // make a set to store the highlighted moves
        Set<ChessPosition> highlights = new HashSet<>();

        // add the initial position
        highlights.add(position);
        // add the rest of the moves using the validMoves function
        Collection<ChessMove> moves = game.validMoves(position);
        for (ChessMove move : moves) {
            highlights.add(move.getEndPosition());
        }

        // call the drawBoard function with the new set of highlighted moves
        BoardPrinter.drawBoard(game.getBoard(), playerColor, highlights);
    }

    public void leave() throws Exception {
        facade.leave(authData.authToken(), gameData.gameID());
    }

    public ChessPosition moveToChessPosition(String move) {
        String cols = "abcdefgh";
        int col = cols.indexOf(move.charAt(0)) + 1;
        int row = Character.getNumericValue(move.charAt(1));

        if (col == 0 || row > 8 || row < 1) {
            return null;
        }
        return new ChessPosition(row, col);
    }

    public void notify(ServerMessage message) {
        // handle what to do when different messages are recieved
        switch (message.getServerMessageType()) {
            // if it's loadgame then we get the game from the message and call redrawboard
            case LOAD_GAME -> {
                this.game = ((LoadGameMessage) message).getGame();
                redrawBoard();
            }
            // if it's notification then we get the message and print it out
            case NOTIFICATION -> print("\n" + ((NotificationMessage) message).getMessage() + "\n");
            // if it's an errormessage then we do the same
            case ERROR -> print("\n" + ((ErrorMessage) message).getErrorMessage() + "\n");
        }
        print(">>> ");
    }
}
