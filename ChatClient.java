import java.io.*;
import java.net.*;
import java.util.Scanner;

/**
 * ChatClient - Connects to ChatServer using Socket Programming
 *
 * Concepts demonstrated:
 *  - Socket connection to server
 *  - SEPARATE THREAD for receiving messages (non-blocking)
 *  - Main thread handles user input (sending)
 *  - Two threads run concurrently per client:
 *      1. MessageReceiver (background thread) — listens for incoming messages
 *      2. Main thread — reads user keyboard input and sends it
 */
public class ChatClient {

    private static final String SERVER_HOST = "localhost";
    private static final int    SERVER_PORT = 12345;

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║         Java Chat Client             ║");
        System.out.println("╚══════════════════════════════════════╝");
        System.out.println("Connecting to " + SERVER_HOST + ":" + SERVER_PORT + "...");

        try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT)) {
            System.out.println("✓ Connected to server!\n");

            // Set up streams
            PrintWriter  out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            // ── THREAD 1: Background thread to RECEIVE messages from server ──
            // This runs concurrently so the user can still type while messages arrive
            MessageReceiver receiver = new MessageReceiver(in);
            Thread receiverThread = new Thread(receiver);
            receiverThread.setDaemon(true);  // Dies when main thread exits
            receiverThread.start();

            // ── MAIN THREAD: Read user input and SEND to server ──
            Scanner scanner = new Scanner(System.in);
            System.out.println("Commands: /users (list users)  |  /quit (exit)");
            System.out.println("─".repeat(42));

            while (true) {
                String input = scanner.nextLine();
                out.println(input);                    // Send message to server

                if (input.equalsIgnoreCase("/quit") || input.equalsIgnoreCase("/exit")) {
                    System.out.println("Disconnecting...");
                    break;
                }
            }

        } catch (ConnectException e) {
            System.err.println("✗ Could not connect. Is the server running on port " + SERVER_PORT + "?");
        } catch (IOException e) {
            System.err.println("Connection error: " + e.getMessage());
        }

        System.out.println("Goodbye!");
    }
}


/**
 * MessageReceiver - Runs in a SEPARATE THREAD to receive server messages.
 *
 * Without this separate thread, the client would block waiting for input
 * from the user and MISS incoming messages from the server.
 *
 * This is the core of the multithreading concept in the client:
 *   - Thread A (main)      → blocks on scanner.nextLine() waiting for USER input
 *   - Thread B (this one)  → blocks on in.readLine() waiting for SERVER messages
 *   Both run simultaneously!
 */
class MessageReceiver implements Runnable {

    private final BufferedReader in;
    private volatile boolean running = true;

    public MessageReceiver(BufferedReader in) {
        this.in = in;
    }

    @Override
    public void run() {
        try {
            String message;
            // Continuously listen for messages from server
            while (running && (message = in.readLine()) != null) {
                System.out.println(message);
            }
        } catch (IOException e) {
            if (running) {
                System.out.println("[Client] Server connection closed.");
            }
        }
    }

    public void stop() {
        running = false;
    }
}
