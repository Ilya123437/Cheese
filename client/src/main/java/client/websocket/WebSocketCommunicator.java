package client.websocket;

import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;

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

    public void onMessage() {

    }

    public void close() throws Exception {
        session.close();
    }

    public void send(UserGameCommand command) throws IOException{
        String json = gson.toJson(command);
        session.getBasicRemote().sendText(json);
    }
}
