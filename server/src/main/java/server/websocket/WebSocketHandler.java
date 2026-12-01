package server.websocket;

import com.google.gson.Gson;
import dataaccess.auth.AuthDAO;
import dataaccess.game.GameDAO;
import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsContext;
import io.javalin.websocket.WsMessageContext;
import websocket.commands.UserGameCommand;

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
        // get the command
        // get the username or who it is

        // make a switch statement that handles all
            // for the CONNECT command we run the connect code
            // for the MAKE_MOVE command we run the make move code
            // for the LEAVE command we run the leave function that removes the connection using the SessionManagers remove function
            // for the RESIGN command we run the onResign function
    }

    public void onClose(WsCloseContext ctx) {

    }

    public void handleConnect () {

    }

    public void handleMakeMove() {

    }

    public void handleLeave() {

    }

    public void handleResign() {

    }


}
