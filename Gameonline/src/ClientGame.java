import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;

public class ClientGame {

    public static final int MAP_WIDTH = 1000;
    public static final int MAP_HEIGHT = 600;

    private final Socket socket;
    private final ObjectInputStream in;
    private final ObjectOutputStream out;
    private final int myId;
    private volatile boolean running = true;
    private final java.util.List<PlayerHandler.Player> players = Collections.synchronizedList(new ArrayList<>());
    private int lastRemaining = 60;
    private Panel panel;
    private JFrame frame;

    public ClientGame(String host, int port) throws IOException {

        socket = new Socket(host, port);
        this.out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());

        myId = in.readInt();
        System.out.println("Client connected" + myId);

        this.frame = new Frame();

        new Thread(() -> listenServer()).start();
    }

    class Frame extends JFrame {
        Frame() {
            setTitle("TagGame ID : " + myId);
            setSize(Server.MAP_WIDTH, Server.MAP_HEIGHT);

            panel = new Panel();
            add(panel);

            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setLocationRelativeTo(null);
            setVisible(true);


        }
    }

    class Panel extends JPanel implements KeyListener {
        Panel() {
            setFocusable(true);
            addKeyListener(this);
        }

        @Override
        public void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;

            g2d.setColor(Color.black);
            g2d.fillRect(0, 0, getWidth(), getHeight());

            synchronized (players) {
                for (PlayerHandler.Player player : players) {
                    if (player.isTagger) {
                        g.setColor(Color.red);
                    } else {
                        g.setColor(Color.blue);
                    }
                    g.fillOval(player.x, player.y, 30, 30);
                    g.setColor(Color.white);
                    g.drawString(player.name + " [" + player.score + "]", player.x - 10, player.y - 12);
                }
            }
            g.setColor(Color.white);
            g.setFont(new Font("Arial", Font.BOLD, 20));
            g.drawString("Time : " + lastRemaining, 10, 10);

        }

        @Override
        public void keyTyped(KeyEvent e) {

        }

        @Override
        public void keyPressed(KeyEvent e) {
            int keyCode = e.getKeyCode();

            switch (keyCode) {
                case KeyEvent.VK_UP:
                    sendCmd("UP");
                    break;
                case KeyEvent.VK_DOWN:
                    sendCmd("DOWN");
                    break;
                case KeyEvent.VK_LEFT:
                    sendCmd("LEFT");
                    break;
                case KeyEvent.VK_RIGHT:
                    sendCmd("RIGHT");
                    break;
            }
        }

        @Override
        public void keyReleased(KeyEvent e) {

        }
    }

    private void sendCmd(String cmd) {
        try {
            out.writeObject(cmd);
            out.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void listenServer() {
        try {
            while (running) {
                Object o = in.readObject();
                if (o instanceof PlayerHandler.GameState) {
                    PlayerHandler.GameState gs = (PlayerHandler.GameState) o;
                    synchronized (players) {
                        players.clear();
                        players.addAll(gs.player);
                    }
                    lastRemaining = gs.remainingSeconds;
                    boolean lastGameOver = gs.gameover;
                    int lastWinner = gs.winnerId;

                    panel.repaint();

                    if (lastGameOver) {
                        String msg;
                        if (lastWinner == -1) {
                            msg = "Game Over";
                        } else if (lastWinner == myId) {
                            msg = "You win";
                        } else {
                            msg = "lastWinner = " + lastWinner;
                        }
                        JOptionPane.showMessageDialog(frame, msg);
                        running = false;
                        break;
                    }
                }
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    public static void main(String[] args) throws IOException {
        String host = "localhost";
        int port = 8080;

        if (args.length >= 1) {
            host = args[0];
        }

        if (args.length >= 2) {
            port = Integer.parseInt(args[1]);
        }

        new ClientGame(host, port);
    }

}