import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

/**
 * ChatServer - Multi-client Chat Server using Sockets + Multithreading
 *
 * Concepts demonstrated:
 *  - ServerSocket for accepting connections
 *  - Thread per client (ClientHandler implements Runnable)
 *  - Synchronized broadcast to all connected clients
 *  - CopyOnWriteArrayList for thread-safe client list
 */
public class ChatServer {

    private static final int PORT = 12345;

    // Thread-safe list of all connected client handlers
    private static final List<ClientHandler> clients = new CopyOnWriteArrayList<>();

    public static void main(String[] args) throws IOException {
        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║     Java Chat Server - Port " + PORT + "    ║");
        System.out.println("╚══════════════════════════════════════╝");

        // Use a thread pool for handling multiple clients efficiently
        ExecutorService threadPool = Executors.newCachedThreadPool();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("[SERVER] Listening on port " + PORT + "...\n");

            // Accept clients in an infinite loop
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("[SERVER] New connection from: " + clientSocket.getInetAddress());

                // Create a handler for this client and submit to thread pool
                ClientHandler handler = new ClientHandler(clientSocket);
                clients.add(handler);
                threadPool.submit(handler); // Each client gets its own thread
            }
        }
    }

    /**
     * Broadcasts a message to ALL connected clients except the sender.
     * synchronized keyword ensures thread safety.
     */
    public static synchronized void broadcast(String message, ClientHandler sender) {
        String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
        String formatted = "[" + timestamp + "] " + message;

        System.out.println("[BROADCAST] " + formatted);

        for (ClientHandler client : clients) {
            if (client != sender) {          // Don't echo back to sender
                client.sendMessage(formatted);
            }
        }
    }

    /**
     * Broadcasts a system message to ALL clients including sender.
     */
    public static synchronized void broadcastSystem(String message) {
        String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
        String formatted = "[" + timestamp + "] *** " + message + " ***";

        System.out.println("[SYSTEM] " + formatted);

        for (ClientHandler client : clients) {
            client.sendMessage(formatted);
        }
    }

    /**
     * Remove a client from the list (called on disconnect)
     */
    public static void removeClient(ClientHandler client) {
        clients.remove(client);
    }

    public static int getClientCount() {
        return clients.size();
    }
}


/**
 * ClientHandler - Manages communication with a single client.
 *
 * Implements Runnable so it can be executed in a separate Thread,
 * enabling the server to handle MULTIPLE clients simultaneously.
 */
class ClientHandler implements Runnable {

    private final Socket socket;
    private PrintWriter out;       // Output stream to client
    private BufferedReader in;     // Input stream from client
    private String username;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            // Set up I/O streams for this client's socket
            out = new PrintWriter(socket.getOutputStream(), true); // auto-flush
            in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            // First message from client is their username
            out.println("Enter your username:");
            username = in.readLine();

            if (username == null || username.isBlank()) {
                username = "Anonymous";
            }

            System.out.println("[SERVER] " + username + " joined. Active users: " + ChatServer.getClientCount());
            ChatServer.broadcastSystem(username + " has joined the chat! (" + ChatServer.getClientCount() + " online)");

            // Main message loop - runs in THIS CLIENT'S THREAD
            String message;
            while ((message = in.readLine()) != null) {
                if (message.equalsIgnoreCase("/quit") || message.equalsIgnoreCase("/exit")) {
                    break;
                } else if (message.equalsIgnoreCase("/users")) {
                    sendMessage("[SERVER] " + ChatServer.getClientCount() + " user(s) online.");
                } else if (!message.isBlank()) {
                    // Broadcast message to all other clients
                    ChatServer.broadcast(username + ": " + message, this);
                    // Echo back to sender with their own message
                    sendMessage("[" + new SimpleDateFormat("HH:mm:ss").format(new Date()) + "] You: " + message);
                }
            }

        } catch (IOException e) {
            System.out.println("[SERVER] Connection lost: " + (username != null ? username : "unknown"));
        } finally {
            disconnect();
        }
    }

    /**
     * Send a message to THIS specific client
     */
    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    /**
     * Clean up resources when client disconnects
     */
    private void disconnect() {
        try {
            ChatServer.removeClient(this);
            if (username != null) {
                ChatServer.broadcastSystem(username + " has left the chat. (" + ChatServer.getClientCount() + " online)");
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public String getUsername() { return username; }
}
