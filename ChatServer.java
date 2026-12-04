import java.io.*;
import java.net.*;
import java.util.concurrent.ConcurrentHashMap;

public class ChatServer {
    private static final int PORT = 5555;
    // Thread-safe registry mapping usernames to their active output streams
    private static ConcurrentHashMap<String, ObjectOutputStream> activeClients = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        System.out.println("CRM Chat Server running on port " + PORT + "...");
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                new Thread(new ClientHandler(clientSocket)).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static class ClientHandler implements Runnable {
        private Socket socket;
        private ObjectInputStream in;
        private ObjectOutputStream out;
        private String username;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        public void run() {
            try {
                out = new ObjectOutputStream(socket.getOutputStream());
                in = new ObjectInputStream(socket.getInputStream());

                // The first message received is treated as the user's login registration
                ChatMessage registration = (ChatMessage) in.readObject();
                username = registration.sender;
                activeClients.put(username, out);
                System.out.println("Connected: " + username);

                // Continuously listen for incoming messages
                while (true) {
                    ChatMessage message = (ChatMessage) in.readObject();
                    routeMessage(message);
                }
            } catch (Exception e) {
                System.out.println("Disconnected: " + username);
            } finally {
                if (username != null) activeClients.remove(username);
                try { socket.close(); } catch (IOException e) {}
            }
        }

        private void routeMessage(ChatMessage msg) throws IOException {
            // Direct Message Routing
            if (activeClients.containsKey(msg.target)) {
                activeClients.get(msg.target).writeObject(msg);
            }
            // Group Chat Broadcasting
            else if (msg.target.contains("Team") || msg.target.contains("Group")) {
                for (ObjectOutputStream clientOut : activeClients.values()) {
                    if (clientOut != this.out) { // Broadcast to everyone except the sender
                        clientOut.writeObject(msg);
                    }
                }
            }
        }
    }
}