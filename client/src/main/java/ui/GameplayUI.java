package ui;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import client.ServerFacade;
import model.AuthData;
import model.GameData;

import java.io.IOException;
import java.util.Locale;
import java.util.Objects;
import java.util.Scanner;

public class GameplayUI {
    private final ServerFacade facade;
    private final GameData gameData;
    private final AuthData authData;
    private final Scanner scanner;
    private final ChessGame.TeamColor playerColor;

    public GameplayUI(ServerFacade facade, AuthData authData, GameData gameData, Scanner scanner, ChessGame.TeamColor playerColor) {
        this.facade = facade;
        this.gameData = gameData;
        this.authData = authData;
        this.scanner = scanner;
        this.playerColor = playerColor;
    }

    public void run() throws IOException, InterruptedException, Exception{
        boolean leftTheGame = false;
        String commands =
                        "- help\n" +
                        "- redraw\n" +
                        "- move\n" +
                        "- resign\n" +
                        "- highlight\n" +
                        "- leave\n";
        while (!leftTheGame) {
            print("\nYou are now playing. Choose from one of the commands." );
            print(commands);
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
                        PreLoginUI preLoginUI = new PreLoginUI();
                        preLoginUI.run();
                    }
                    default -> print("Invalid command");
                }
            } catch (IOException | InterruptedException error) {
                print("A problem occurred with the server try again\n");
            } catch (RuntimeException error) {
                print("Something went wrong try again\n");
            }
        }
    }

    public void print(String thingToPrint) {
        System.out.print(thingToPrint);
    }

    public void redrawBoard() {
        BoardPrinter.drawBoard(gameData.game().getBoard(), playerColor);
    }

    public void makeMove() {
        // take in a move from the user somehow
        print("Enter where you want to move from (Ex. e2): ");
        String start = scanner.nextLine();
        print("Enter where you want to move to (Ex. e4): ");
        String end = scanner.nextLine();

        // validate that the user actually put a move in
        if (Objects.equals(start, "") || Objects.equals(end, "")) {
            print("You didn't enter either a start or end position");
            return;
        }

        // turn the move into a ChessPosition class


        // validate that the move is legal
            // does the start position have a piece
            // does the end position have a piece of the same color

        // if the move is a promotion then we need to prompt the user for what piece they wanna promote to
            // need to save that piece so we can pass it into the chessmove call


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
        // this one gonna be hard too
    }

    public void leave() throws Exception {
        facade.leave(authData.authToken(), gameData.gameID());
    }

    public ChessPosition moveToChessPosition(String move) {

    }

}
