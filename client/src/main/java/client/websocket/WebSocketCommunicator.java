package client.websocket;

import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

public class WebSocketCommunicator extends Endpoint implements MessageHandler {
    private final Session session;
    private final ServerMessageObserver messageHandler;
    private final Gson gson = new Gson();

    public WebSocketCommunicator(String url, ServerMessageObserver messageHandler) throws URISyntaxException, DeploymentException, IOException {
        this.messageHandler = messageHandler;

        URI uri = new URI("ws://" + url + "/ws");
        WebSocketContainer container = ContainerProvider.getWebSocketContainer();
        this.session = container.connectToServer(this, uri);

        this.session.addMessageHandler(this);
    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
    }

    public void onMessage(String json) {
        // need to get the command and see what type it is
        ServerMessage message = gson.fromJson(json, ServerMessage.class);
        ServerMessage.ServerMessageType type = message.getServerMessageType();

        // then deserialize it to a specific record based on the type
        // send it off to the user or users involved
        if (type == ServerMessage.ServerMessageType.LOAD_GAME) {
            messageHandler.notify(gson.fromJson(json, LoadGameMessage.class));
        } else if (type == ServerMessage.ServerMessageType.NOTIFICATION) {
            messageHandler.notify(gson.fromJson(json, NotificationMessage.class));
        } else if (type == ServerMessage.ServerMessageType.ERROR) {
            messageHandler.notify(gson.fromJson(json, ErrorMessage.class));
        }
    }

    public void close() throws Exception {
        session.close();
    }

    public void send(UserGameCommand command) throws IOException{
        String json = gson.toJson(command);
        session.getBasicRemote().sendText(json);
    }
}
