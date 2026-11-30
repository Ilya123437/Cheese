package server.websocket;

import io.javalin.websocket.WsContext;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    private final Map<Integer, Set<WsContext>> games = new ConcurrentHashMap<>();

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

}
