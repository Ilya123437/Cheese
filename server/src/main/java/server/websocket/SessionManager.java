package server.websocket;

import com.google.gson.Gson;
import io.javalin.websocket.WsContext;
import server.Server;
import websocket.messages.ServerMessage;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    private final Map<Integer, Set<WsContext>> games = new ConcurrentHashMap<>();
    private final Gson gson = new Gson();

    public void add(Integer gameID, WsContext connection) {
        if (games.get(gameID) == null) {
            games.put(gameID, ConcurrentHashMap.newKeySet());
            }
        Set<WsContext> game = games.get(gameID);
        game.add(connection);
    }

    public void remove(Integer gameID, WsContext connection) {
        Set<WsContext> connections = games.get(gameID);
        if (connections != null) {
            connections.remove(connection);
        }
    }

    public void sendToOne(WsContext connection, ServerMessage message) {
        if (connection.session.isOpen()) {
            connection.send(gson.toJson(message));
        }
    }

    public void sendToMany(Integer gameID, WsContext skippedConnection, ServerMessage message) {
        Set<WsContext> connections = games.get(gameID);
        if (connections == null) {
            return;
        }

        for (WsContext connection : connections) {
            if (skippedConnection == null || !connection.sessionId().equals(skippedConnection.sessionId())) {
                sendToOne(connection, message);
            }
        }
    }

}
