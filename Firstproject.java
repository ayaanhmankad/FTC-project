import java.awt.*;
import java.awt.event.*;
import java.util.Random;
import javax.swing.*;

public class Firstproject extends JPanel {

   
    double x, y;
    double heading = 0;

    double targetX = 300, targetY = 300;

    final int ROBOT_SIZE = 15;
    final int RADIUS = ROBOT_SIZE / 2;

    double integral = 0;
    double lastError = 0;

    double Kp = 1.3;
    double Ki = 0.0;
    double Kd = 0.8;

    int opMode = 0; // 0 AUTO, 1 TELEOP

    boolean forward, back, left, right;

    
    java.util.List<Rectangle> obstacles = new java.util.ArrayList<>();
    Random rand = new Random();

    
    public Firstproject() {
        setFocusable(true);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (opMode == 0) {
                    targetX = e.getX();
                    targetY = e.getY();
                }
            }
        });
    }

    void initWorld() {
        generateObstacles();
        spawnRobotSafe();
    }

    void spawnRobotSafe() {

        int w = getWidth();
        int h = getHeight();

        while (true) {
            x = 50 + rand.nextInt(Math.max(1, w - 100));
            y = 50 + rand.nextInt(Math.max(1, h - 100));

            if (!collides(x, y)) break;
        }
    }

    // =========================
    // OBSTACLES
    // =========================
    void generateObstacles() {

        obstacles.clear();

        int w = getWidth();
        int h = getHeight();

        int count = 30;

        for (int i = 0; i < count; i++) {

            int ow = 40 + rand.nextInt(80);
            int oh = 40 + rand.nextInt(80);

            int ox = rand.nextInt(Math.max(1, w - ow));
            int oy = rand.nextInt(Math.max(1, h - oh));

            Rectangle r = new Rectangle(ox, oy, ow, oh);

            boolean overlap = false;
            for (Rectangle o : obstacles) {
                if (o.intersects(r)) {
                    overlap = true;
                    break;
                }
            }

            if (!overlap) obstacles.add(r);
        }
    }

    // =========================
    void switchMode(int mode) {
        opMode = mode;
        integral = 0;
        lastError = 0;
    }

    void update() {
        if (opMode == 0) autoMove();
        else teleop();
        repaint();
    }

    
    void autoMove() {

        double dx = targetX - x;
        double dy = targetY - y;

        double dist = Math.hypot(dx, dy);
        if (dist < 5) return;

        // GOAL VECTOR
        double gx = dx / dist;
        double gy = dy / dist;

        
        double ax = 0;
        double ay = 0;

        for (Rectangle r : obstacles) {

            double cx = r.getCenterX();
            double cy = r.getCenterY();

            double ox = x - cx;
            double oy = y - cy;

            double d = Math.hypot(ox, oy);

            if (d < 150 && d > 0) {

                double strength = (150 - d) / 150.0;

                double nx = ox / d;
                double ny = oy / d;

                ax += nx * strength;
                ay += ny * strength;

               
                ax += (-ny) * strength * 0.7;
                ay += (nx) * strength * 0.7;
            }
        }

       
        double m = 60;

        if (x < m) ax += (m - x) / m;
        if (x > getWidth() - m) ax -= (x - (getWidth() - m)) / m;

        if (y < m) ay += (m - y) / m;
        if (y > getHeight() - m) ay -= (y - (getHeight() - m)) / m;

        // COMBINE FIELD
        double fx = gx + ax * 1.8;
        double fy = gy + ay * 1.8;

        double mag = Math.hypot(fx, fy);

        // EMERGENCY ESCAPE
        if (mag < 0.05) {
            heading += 30;
            mag = 1;
        }

        fx /= mag;
        fy /= mag;

      
        double desired = Math.toDegrees(Math.atan2(fy, fx));
        double error = normalizeAngle(desired - heading);

        integral += error;
        double derivative = error - lastError;

        double turn = Kp * error + Ki * integral + Kd * derivative;
        lastError = error;

        heading += turn * 0.12;

        // LOOK-AHEAD COLLISION PREVENTION
        double speed = Math.min(3, dist * 0.06);

        double rad = Math.toRadians(heading);

        double nx = x + Math.cos(rad) * speed;
        double ny = y + Math.sin(rad) * speed;

        if (!collides(nx, ny)) {
            x = nx;
            y = ny;
        } else {
            heading += 25;
        }
    }

    // =========================
    void teleop() {

        double speed = 3;

        if (left) heading -= 3;
        if (right) heading += 3;

        double rad = Math.toRadians(heading);

        double move = 0;
        if (forward) move += speed;
        if (back) move -= speed;

        double nx = x + Math.cos(rad) * move;
        double ny = y + Math.sin(rad) * move;

        if (!collides(nx, ny)) {
            x = nx;
            y = ny;
        }
    }

    // =========================
    boolean collides(double nx, double ny) {

        if (nx < 0 || ny < 0 || nx > getWidth() - ROBOT_SIZE || ny > getHeight() - ROBOT_SIZE)
            return true;

        Rectangle bot = new Rectangle((int) nx, (int) ny, ROBOT_SIZE, ROBOT_SIZE);

        for (Rectangle r : obstacles) {
            if (bot.intersects(r)) return true;
        }

        return false;
    }

    double normalizeAngle(double a) {
        while (a > 180) a -= 360;
        while (a < -180) a += 360;
        return a;
    }

    // =========================
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g;

        g2.setColor(Color.BLUE);
        g2.fillRect(0, 0, getWidth(), getHeight());

        g2.setColor(Color.WHITE);
        g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);

        g2.setColor(Color.DARK_GRAY);
        for (Rectangle r : obstacles) {
            g2.fillRect(r.x, r.y, r.width, r.height);
        }

        g2.setColor(Color.RED);
        g2.fillOval((int) targetX - 5, (int) targetY - 5, 10, 10);

        g2.setColor(Color.BLACK);
        g2.fillOval((int) x, (int) y, ROBOT_SIZE, ROBOT_SIZE);

        g2.setColor(Color.WHITE);
        int lx = (int) (x + Math.cos(Math.toRadians(heading)) * 25);
        int ly = (int) (y + Math.sin(Math.toRadians(heading)) * 25);
        g2.drawLine((int) x + RADIUS, (int) y + RADIUS, lx, ly);

        g2.drawString("ENTER=AUTO | SPACE=TELEOP | CLICK=TARGET", 10, 20);
    }

    // =========================
    public static void main(String[] args) {

        Firstproject panel = new Firstproject();

        JFrame frame = new JFrame("Robot Simulator");
        frame.setSize(800, 800);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(panel);
        frame.setVisible(true);

        javax.swing.Timer init = new javax.swing.Timer(100, e -> {
            if (panel.getWidth() > 0) {
                panel.initWorld();
                ((javax.swing.Timer) e.getSource()).stop();
            }
        });
        init.start();

        panel.requestFocusInWindow();

        panel.addKeyListener(new KeyAdapter() {

            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_W -> panel.forward = true;
                    case KeyEvent.VK_S -> panel.back = true;
                    case KeyEvent.VK_A -> panel.left = true;
                    case KeyEvent.VK_D -> panel.right = true;
                    case KeyEvent.VK_ENTER -> panel.switchMode(0);
                    case KeyEvent.VK_SPACE -> panel.switchMode(1);
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_W -> panel.forward = false;
                    case KeyEvent.VK_S -> panel.back = false;
                    case KeyEvent.VK_A -> panel.left = false;
                    case KeyEvent.VK_D -> panel.right = false;
                }
            }
        });

        new javax.swing.Timer(20, e -> panel.update()).start();
    }
}