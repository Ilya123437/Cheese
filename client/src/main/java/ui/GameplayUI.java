package ui;

import chess.ChessGame;
import chess.ChessMove;
import client.ServerFacade;
import model.AuthData;
import model.GameData;

import java.io.IOException;
import java.util.Locale;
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
        // this ones gonna be tough so imma work on it last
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

}
