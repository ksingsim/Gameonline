import javax.swing.*;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Map;

public class PlayerHandler {
    //---------------------Player-------------------------------------//
    public static class Player implements Serializable {
        private static final long serialVersionUID = 1L;
        public  int id ;
        public  int x , y ;
        public  int score ;
        public  boolean isTagger ;
        public  String name;

        //constructor
        Player(int id, int x, int y, boolean isTagger) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.score = 0;
            this.isTagger = isTagger;
            this.name = "P : " + id;
        }
        @Override
        public String toString() {
            return "Player" + id + " (" + x + "," + y + ")" + "Score : " + score + "Tag : " + isTagger;
        }

    }

    //-----------------------GameState-------------------//
    public static class GameState implements Serializable {
        private static final long serialVersionUID = 2L;
        public ArrayList<Player> player ;
        int remainingSeconds ;
        public boolean gameover ;
        int winnerId ;

        //constructer
        public GameState(ArrayList<Player> player, int remainingSeconds, boolean gameover, int winnerId) {
            this.player = player;
            this.remainingSeconds = remainingSeconds;
            this.gameover = gameover;
            this.winnerId = winnerId;
        }

    }
//----------------------------ClientHandler------------------------//
    public static class ClientHandler implements Runnable {
        private Socket socket;
        private int playerId ;
        private Map<Integer, Player> players ;
        private ObjectInputStream in;
        private ObjectOutputStream out;

        ClientHandler(Socket socket, int playerId, Map<Integer, Player> players) {
            this.socket = socket;
            this.playerId = playerId;
            this.players = players;
        }

        @Override
        public void run() {
            try{
                out = new ObjectOutputStream(socket.getOutputStream());
                out.flush();
                in = new ObjectInputStream(socket.getInputStream());

                out.writeInt(playerId);
                out.flush();

                while(true){
                    Object obj = in.readObject();
                    if(obj instanceof String){
                        String cmd = (String)obj;
                        handleCommand(players.get(playerId), cmd);

                        Server.broadcastPlayer();
                    }
                }
            }
            catch(Exception e){
                System.out.println("Player"+playerId+" Error"+e.getMessage());
            } finally {
                players.remove(playerId);
                try {
                    socket.close();
                }
                catch (IOException ignored) {}
            }

        }
        private void handleCommand(Player player, String cmd){
            if (player == null || Server.isGameOver()) return;

            int speed = 5;

            switch (cmd) {
                case "UP": player.y -= speed;
                break;
                case "DOWN": player.y += speed;
                break;
                case "LEFT": player.x -= speed;
                break;
                case "RIGHT": player.x += speed;
                break;
            }

            player.x = Math.max(0, Math.min(player.x, Server.MAP_WIDTH - 30));
            player.y = Math.max(0, Math.min(player.y, Server.MAP_HEIGHT - 30));

            synchronized (players) {
                Player tagger = getTagger();
                if (tagger != null && tagger.id == playerId) {
                    for(Player other : players.values()){
                        if(other.id != player.id){
                            double dist = Math.hypot(other.x -  player.x, other.y - player.y);
                            if(dist < 30) {
                                tagger.score++;
                                tagger.isTagger = false;
                                other.isTagger = true;
                                System.out.println("Player : " + tagger.id + "tagger player : " + other.id);
                                break;

                            }
                        }
                    }
                }
            }
        }
        private Player getTagger() {
            for(Player player : players.values()){
                if(player.isTagger) return player;

            }
            return null;

        }

        public void sendGameState(GameState gs) {
            try {
                if (out != null) {
                    out.reset();
                    out.writeObject(gs);
                    out.flush();
                }
            }
            catch (IOException e) {
                System.out.println("Player"+playerId+" Error"+e.getMessage());
            }
        }

    }

}
