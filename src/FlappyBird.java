import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import javax.sound.sampled.*;
import javax.swing.*;

public class FlappyBird extends JPanel implements ActionListener, KeyListener {
    private static final long serialVersionUID = 1L;

    private final int boardWidth = 700;
    private final int boardHeight = 700;

    private Image backgroundImg;
    private Image birdImg;
    private Image topPipeImg;
    private Image bottomPipeImg;

    private final int birdStartX = boardWidth / 8;
    private final int birdStartY = boardHeight / 2;
    private final int birdWidth = 42;
    private final int birdHeight = 30;
    private final int pipeStartX = boardWidth;
    private final int pipeWidth = 80;
    private final int pipeHeight = 640;

    private class Bird {
        int x = birdStartX;
        int y = birdStartY;
        int width = birdWidth;
        int height = birdHeight;
        Image img;

        Bird(Image img) { this.img = img; }
    }

    private class Pipe {
        int x = pipeStartX;
        int y;
        int width = pipeWidth;
        int height = pipeHeight;
        Image img;
        boolean passed = false;

        Pipe(Image img, int y) {
            this.img = img;
            this.y = y;
        }
    }

    private Bird bird;
    private final ArrayList<Pipe> pipes = new ArrayList<>();
    private int velocityX = -4;
    private int velocityY = 0;
    private final int gravity = 1;

    private final Timer gameLoop;
    private final Timer placePipeTimer;
    private boolean started = false;
    private boolean paused = false;
    private boolean gameOver = false;
    private int score = 0;
    private int highScore;
    private final java.util.prefs.Preferences preferences =
            java.util.prefs.Preferences.userNodeForPackage(FlappyBird.class);

    public FlappyBird() {
        setPreferredSize(new Dimension(boardWidth, boardHeight));
        setFocusable(true);
        addKeyListener(this);

        backgroundImg = loadImage("flappybirdbg.png");
        birdImg = loadImage("flappybird.png");
        topPipeImg = loadImage("toppipe.png");
        bottomPipeImg = loadImage("bottompipe.png");

        bird = new Bird(birdImg);
        highScore = preferences.getInt("highScore", 0);

        placePipeTimer = new Timer(1500, e -> placePipes());
        gameLoop = new Timer(1000 / 60, this);
    }

    private Image loadImage(String fileName) {
        java.net.URL resource = getClass().getResource("/" + fileName);
        if (resource == null) {
            resource = getClass().getResource("./" + fileName);
        }
        if (resource == null) {
            throw new IllegalStateException("Image not found: " + fileName
                    + ". Put it beside FlappyBird.java or on the classpath.");
        }
        return new ImageIcon(resource).getImage();
    }

    private void placePipes() {
        int randomPipeY = (int) (-(pipeHeight / 4)
                - Math.random() * (pipeHeight / 2));
        int openingSpace = boardHeight / 4;
        pipes.add(new Pipe(topPipeImg, randomPipeY));
        pipes.add(new Pipe(bottomPipeImg,
                randomPipeY + pipeHeight + openingSpace));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.drawImage(backgroundImg, 0, 0, boardWidth, boardHeight, null);

        if (started) {
            for (Pipe pipe : pipes) {
                g.drawImage(pipe.img, pipe.x, pipe.y,
                        pipe.width, pipe.height, null);
            }
        }
        g.drawImage(bird.img, bird.x, bird.y, bird.width, bird.height, null);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 24));
        g.drawString("Score: " + score, 10, 32);
        g.setFont(new Font("Arial", Font.PLAIN, 18));
        g.drawString("Best: " + highScore, 10, 58);

        if (!started) {
            drawOverlay(g);
            drawCentered(g, "FLAPPY BIRD", 270, 32, Font.BOLD);
            drawCentered(g, "Press SPACE to start", 315, 20, Font.PLAIN);
            drawCentered(g, "SPACE: flap     P: pause", 350, 16, Font.PLAIN);
        } else if (paused) {
            drawOverlay(g);
            drawCentered(g, "PAUSED", 300, 32, Font.BOLD);
            drawCentered(g, "Press P to continue", 338, 18, Font.PLAIN);
        } else if (gameOver) {
            drawOverlay(g);
            drawCentered(g, "GAME OVER", 295, 30, Font.BOLD);
            drawCentered(g, "Press SPACE to restart", 335, 18, Font.PLAIN);
        }
    }

    private void drawOverlay(Graphics g) {
        g.setColor(new Color(0, 0, 0, 145));
        g.fillRect(0, 0, boardWidth, boardHeight);
        g.setColor(Color.WHITE);
    }

    private void drawCentered(Graphics g, String text, int y, int size, int style) {
        g.setFont(new Font("Arial", style, size));
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (boardWidth - metrics.stringWidth(text)) / 2, y);
    }

    private void startGame() {
        started = true;
        paused = false;
        gameOver = false;
        bird.y = birdStartY;
        velocityY = -9;
        pipes.clear();
        score = 0;
        placePipeTimer.start();
        gameLoop.start();
        playSound(620, 90);
        repaint();
    }

    private void move() {
        velocityY += gravity;
        bird.y += velocityY;
        bird.y = Math.max(bird.y, 0);

        for (Pipe pipe : pipes) {
            pipe.x += velocityX;

            if (!pipe.passed && pipe.img == topPipeImg
                    && bird.x > pipe.x + pipe.width) {
                score++;
                pipe.passed = true;
                playSound(880, 100);
            }

            if (collision(bird, pipe)) {
                endGame();
                return;
            }
        }

        if (bird.y > boardHeight) {
            endGame();
        }
    }

    private boolean collision(Bird a, Pipe b) {
        return a.x < b.x + b.width && a.x + a.width > b.x
                && a.y < b.y + b.height && a.y + a.height > b.y;
    }

    private void endGame() {
        if (gameOver) return;
        gameOver = true;
        if (score > highScore) {
            highScore = score;
            preferences.putInt("highScore", highScore);
        }
        placePipeTimer.stop();
        gameLoop.stop();
        playSound(180, 260);
        repaint();
    }

    private void togglePause() {
        if (!started || gameOver) return;
        paused = !paused;
        if (paused) {
            gameLoop.stop();
            placePipeTimer.stop();
        } else {
            gameLoop.start();
            placePipeTimer.start();
        }
        repaint();
    }

    // Generates short sound effects in Java; no extra sound files are needed.
    private void playSound(int frequency, int durationMs) {
        Thread soundThread = new Thread(() -> {
            float sampleRate = 44100;
            AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
            SourceDataLine line = null;
            try {
                line = AudioSystem.getSourceDataLine(format);
                line.open(format);
                line.start();
                int samples = (int) (sampleRate * durationMs / 1000);
                byte[] buffer = new byte[1024];
                int sampleIndex = 0;
                while (sampleIndex < samples) {
                    int count = Math.min(buffer.length / 2, samples - sampleIndex);
                    for (int i = 0; i < count; i++, sampleIndex++) {
                        double fade = 1.0 - (double) sampleIndex / samples;
                        short value = (short) (Math.sin(2 * Math.PI * frequency
                                * sampleIndex / sampleRate) * 9000 * fade);
                        buffer[i * 2] = (byte) value;
                        buffer[i * 2 + 1] = (byte) (value >> 8);
                    }
                    line.write(buffer, 0, count * 2);
                }
                line.drain();
            } catch (LineUnavailableException | IllegalArgumentException ignored) {
                // The game remains playable if the computer has no audio output.
            } finally {
                if (line != null) {
                    line.stop();
                    line.close();
                }
            }
        }, "game-sound");
        soundThread.setDaemon(true);
        soundThread.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (started && !paused && !gameOver) {
            move();
            repaint();
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_P) {
            togglePause();
        } else if (e.getKeyCode() == KeyEvent.VK_SPACE) {
            if (!started || gameOver) {
                startGame();
            } else if (!paused) {
                velocityY = -9;
                playSound(620, 70);
            }
        }
    }

    @Override public void keyTyped(KeyEvent e) {}
    @Override public void keyReleased(KeyEvent e) {}
}
