package server.websocket;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.javalin.websocket.WsContext;
import websocket.messages.ServerMessage;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    private final Map<Integer, Set<WsContext>> games = new ConcurrentHashMap<>();
    private final Gson gson = new GsonBuilder().enableComplexMapKeySerialization().create();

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

    public void removeFromAll(WsContext connection) {
        // loop through all the games
        for (Set<WsContext> connections : games.values()) {
            WsContext connectionToRemove = null;
            // loop through all the sessions in that game
            for (WsContext conn : connections) {

                // if it matches the connection given
                if (conn.sessionId().equals(connection.sessionId())) {
                    connectionToRemove = conn;
                }
            }
            // then we delete it
            if (connectionToRemove != null) {
                connections.remove(connectionToRemove);
            }
        }

    }
}
