# Java Chat Application
### Concepts: Socket Programming + Multithreading + Client-Server Architecture

---

## Files
| File | Description |
|------|-------------|
| `ChatServer.java` | Server — accepts multiple clients, broadcasts messages |
| `ChatClient.java` | Client — connects to server, send/receive in parallel |

---

## How to Run

### 1. Compile
```bash
javac ChatServer.java ChatClient.java
```

### 2. Start the Server (Terminal 1)
```bash
java ChatServer
```
Output:
```
[SERVER] Listening on port 12345...
```

### 3. Connect Clients (open multiple terminals)
```bash
java ChatClient   # Terminal 2
java ChatClient   # Terminal 3
java ChatClient   # Terminal 4 ... (unlimited)
```

---

## Built-in Commands
| Command | Description |
|---------|-------------|
| `/users` | Show number of online users |
| `/quit`  | Disconnect from server |

---

## Architecture

```
┌─────────────────────────────────────────────┐
│               ChatServer                    │
│  ServerSocket (port 12345)                  │
│                                             │
│  ┌──────────────┐  ┌──────────────┐        │
│  │ ClientHandler│  │ ClientHandler│  ...    │
│  │  (Thread 1)  │  │  (Thread 2)  │        │
│  └──────┬───────┘  └──────┬───────┘        │
│         │   broadcast()   │                 │
│         └────────┬────────┘                 │
└──────────────────┼──────────────────────────┘
                   │ Socket (TCP)
     ┌─────────────┴──────────────┐
     │          ChatClient        │
     │  Thread A: send (main)     │
     │  Thread B: receive (bg)    │
     └────────────────────────────┘
```

## Key Concepts

### Socket Programming
- `ServerSocket(12345)` — server listens on a port
- `serverSocket.accept()` — blocks until a client connects, returns a `Socket`
- `Socket("localhost", 12345)` — client opens TCP connection
- `PrintWriter` / `BufferedReader` — I/O streams over the socket

### Multithreading
- **Server side**: each client gets its own `ClientHandler` thread via `ExecutorService`
- **Client side**: `MessageReceiver` runs in a background thread so sending and receiving happen simultaneously
- `synchronized broadcast()` — prevents race conditions when multiple threads write at once
- `CopyOnWriteArrayList` — thread-safe list of connected clients

### Client-Server Architecture
- Server is the single source of truth
- Clients never communicate directly — all messages route through the server
- Server fans out each message to all other connected clients
