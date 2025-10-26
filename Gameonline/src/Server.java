
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;




public class Server {

    public static final int port = 8080;

    public static final int MAP_WIDTH = 1000;
    public static final int MAP_HEIGHT = 600;

    private static final Map<Integer, PlayerHandler.Player> players = Collections.synchronizedMap(new HashMap<>());
    private static final Map<Integer, PlayerHandler.ClientHandler> handlers = Collections.synchronizedMap(new HashMap<>());



    private static int nextId = 1;
    private static volatile int remainingSeconds = 60;
    private static volatile boolean gameOver = false;
    private static volatile int winner = -1;

    public static void main(String[] args) throws IOException {

        ServerSocket serverSocket = new ServerSocket(port);
        System.out.println("Server is listening on port " + port);

        new Thread(() -> Server.gameTimer()).start();

        while (true) {
            Socket socket = serverSocket.accept();
            System.out.println("Accepted connection from " + socket.getInetAddress());

            int playerId = nextId++;
            int[] spawnPoint = fingSpawn();

            boolean isTagger = (playerId == 1);
            PlayerHandler.Player player = new PlayerHandler.Player(playerId, spawnPoint[0], spawnPoint[1], (playerId==1));
            players.put(playerId, player);

            PlayerHandler.ClientHandler handler = new PlayerHandler.ClientHandler(socket, playerId, players);
            handlers.put(playerId, handler);
            new Thread(handler).start();

            broadcastPlayer();

        }

    }
    private static int[] fingSpawn() {
        Random random = new Random();

           int px = random.nextInt(MAP_WIDTH - 30);
           int py = random.nextInt(MAP_HEIGHT - 30);



        return new int[]{50 , 50};
    }

    private static void gameTimer() {
        while (!gameOver) {
            try {
                Thread.sleep(1000);
            }
            catch (InterruptedException e) {}

        remainingSeconds--;
        broadcastPlayer();

        if (remainingSeconds <= 0) {
            gameOver = true;

            synchronized (players) {
                int best = -1;
                int bestId = -1;
                boolean tie = false;
                for (PlayerHandler.Player player : players.values()) {
                    if (player.score > best) {
                        best = player.score;
                        bestId = player.id;
                        tie = false;
                    } else if (player.score == best) {
                        tie = true;
                        bestId = -1;
                    }
                    winner = tie ? -1 : bestId;
                }
                gameOver = true;
                System.out.println(winner + " wins!");
                broadcastPlayer();
            }
            }
        }
    }

    public static void broadcastPlayer() {
        ArrayList<PlayerHandler.Player> snap;
        synchronized (players) {
            snap = new ArrayList<>(players.values());
        }
        PlayerHandler.GameState gs = new PlayerHandler.GameState(snap, remainingSeconds, gameOver, winner);
        synchronized (handlers) {
            for (Map.Entry<Integer, PlayerHandler.ClientHandler> entry : handlers.entrySet()) {
                PlayerHandler.ClientHandler ch = entry.getValue();
                if (ch != null) {
                    ch.sendGameState(gs);
                }
            }
        }
    }

    public static boolean isGameOver() {
        return gameOver;
    }
}
