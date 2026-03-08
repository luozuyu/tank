package com.company.game01;

import cn.hutool.core.util.RandomUtil;
import lombok.Getter;
import lombok.Setter;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static com.company.game01.GameUtil.*;

@Getter
@Setter
public class Tank {
    protected static final Image[] heroImages = {
            getImage("/static/p1_u.gif"),
            getImage("/static/p1_d.gif"),
            getImage("/static/p1_l.gif"),
            getImage("/static/p1_r.gif"),
    };

    protected static final Image[] enemyImages = {
            getImage("/static/enemy_u.gif"),
            getImage("/static/enemy_d.gif"),
            getImage("/static/enemy_l.gif"),
            getImage("/static/enemy_r.gif"),
    };

    public static final byte RADIUS = 25;
    public static final byte DEFAULT_SPEED = 5;
    public static final byte DEFAULT_HP = 100;

    public static final byte STATE_STAND = 0;
    public static final byte STATE_MOVE = 1;
    public static final byte STATE_DIE = 2;

    private int x, y;
    private String name = getRandomName();
    private byte dir;
    private boolean visible = true;
    private byte state = STATE_STAND;
    private byte spdOff = 0;
    private int speed = DEFAULT_SPEED + spdOff;
    private int hp = DEFAULT_HP;
    private Color color = this instanceof EnemyTank ? Color.GREEN : Color.YELLOW;

    private final List<Bullet> bullets = new ArrayList<>(3);
    private final BloodBar bloodBar = new BloodBar();
    private static final ObjectPool<Bullet> BULLET_POOL = new ObjectPool<>(Bullet::new, 18, 32);

    public Tank() {
    }

    public Tank(int x, int y, byte dir, String name) {
        this.x = x;
        this.y = y;
        this.dir = dir;
        this.name = "".equals(name) ? getRandomName() : name;
    }

    public Tank rebuild(int x, int y, byte dir) {
        this.x = x;
        this.y = y;
        this.hp = DEFAULT_HP;
        this.dir = dir;
        this.preX = x;
        this.preY = y;
        this.state = STATE_STAND;
        this.visible = true;
        return this;
    }

    public void draw(Graphics g) {
        drawTank(g);
        drawBullets(g);
        bloodBar.draw(g);
        logic();
    }

    private int preX = -1, preY = -1;

    public void back() {
        if (preX != -1 && preY != -1) {
            x = preX;
            y = preY;
        }
    }

    private void move() {
        preX = x;
        preY = y;
        switch (dir) {
            case DIR_UP:
                if (y > RADIUS + GameFrame.TOP + Tank.BloodBar.HEIGHT) y -= speed;
                break;
            case DIR_DOWN:
                if (y + RADIUS + GameFrame.TOP < FRAME_HEIGHT) y += speed;
                break;
            case DIR_LEFT:
                if (x > RADIUS) x -= speed;
                break;
            case DIR_RIGHT:
                if (x + RADIUS < FRAME_WIDTH) x += speed;
                break;
        }
    }

    private long fireTime;

    /**
     * 开火
     */
    public void fire() {
        long millis = System.currentTimeMillis();
        if (millis - fireTime < 100 || bullets.size() >= 3) return;
        int bulletX = x;
        int bulletY = y;
        switch (dir) {
            case DIR_UP:
                bulletY -= RADIUS;
                break;
            case DIR_DOWN:
                bulletY += RADIUS;
                break;
            case DIR_LEFT:
                bulletX -= RADIUS;
                break;
            case DIR_RIGHT:
                bulletX += RADIUS;
                break;
        }
        // 对象池获取，并初始化坐标等
        bullets.add(BULLET_POOL.get().rebuild(bulletX, bulletY, dir, color));
        fireTime = millis;
    }

    private void drawTank(Graphics g) {
        g.setColor(Color.white);
        g.drawString(name, x - RADIUS, y - RADIUS - BloodBar.HEIGHT * 3);
        if (this instanceof EnemyTank) {
            g.drawImage(enemyImages[dir], x - RADIUS, y - RADIUS, RADIUS << 1, RADIUS << 1, null);
            ((EnemyTank) this).ai();
        } else {
            g.drawImage(heroImages[dir], x - RADIUS, y - RADIUS, RADIUS << 1, RADIUS << 1, null);
        }
    }

    public void drawBullets(Graphics g) {
        for (int i = 0; i < bullets.size(); i++) {
            Bullet bullet = bullets.get(i);
            if (bullet.isVisible()) {
                bullet.draw(g);
            } else {
                BULLET_POOL.ret(bullet);
                bullets.remove(bullet);
            }
        }
    }

    private void logic() {
        switch (state) {
            case STATE_STAND:
                break;
            case STATE_MOVE:
                move();
                break;
            case STATE_DIE:
                break;
        }
    }

    /**
     * 血条
     */
    class BloodBar {
        public static final int WIDTH = RADIUS << 1;
        public static final int HEIGHT = 5;

        public void draw(Graphics g) {
            g.setColor(Color.YELLOW); // 黄色底色
            g.fillRect(x - RADIUS, y - RADIUS - HEIGHT * 2, WIDTH, HEIGHT);
            g.setColor(Color.RED); // 红色血条
            g.fillRect(x - RADIUS, y - RADIUS - HEIGHT * 2, hp * WIDTH / DEFAULT_HP, HEIGHT);
            g.setColor(Color.WHITE); // 白色边框
            g.drawRect(x - RADIUS, y - RADIUS - HEIGHT * 2, WIDTH, HEIGHT);
        }
    }

    private final Rectangle rectangle = new Rectangle();

    public Rectangle getRect() {
        // return new Rectangle(x - RADIUS, y - RADIUS, RADIUS << 1, RADIUS << 1);
        rectangle.x = x - RADIUS;
        rectangle.y = y - RADIUS;
        rectangle.width = RADIUS << 1;
        rectangle.height = RADIUS << 1;
        return rectangle;
    }

    @Override
    public String toString() {
        return "Tank{" +
                "x=" + x +
                ", y=" + y +
                ", dir=" + dir +
                ", name='" + name + '\'' +
                ", visible=" + visible +
                ", preX=" + preX +
                ", preY=" + preY +
                '}';
    }
}

/**
 * 敌方坦克
 */
class EnemyTank extends Tank {

    private long moveTime;

    public EnemyTank() {
    }

    protected void ai() {
        long millis = System.currentTimeMillis();
        if (millis - moveTime > ENEMY_AI_INTERVAL) {
            moveTime = millis;
            int[] dirs; // 定义改变方向的范围
            if (getY() <= RADIUS + GameFrame.TOP + Tank.BloodBar.HEIGHT * 6) {
                dirs = new int[]{DIR_DOWN, DIR_LEFT, DIR_RIGHT};
            } else if (getY() + RADIUS >= FRAME_HEIGHT) {
                dirs = new int[]{DIR_UP, DIR_LEFT, DIR_RIGHT};
            } else if (getX() <= RADIUS) {
                dirs = new int[]{DIR_UP, DIR_DOWN, DIR_RIGHT};
            } else if (getX() + RADIUS >= FRAME_WIDTH) {
                dirs = new int[]{DIR_UP, DIR_DOWN, DIR_LEFT};
            } else {
                dirs = new int[]{DIR_UP, DIR_DOWN, DIR_LEFT, DIR_RIGHT};
            }
            setDir((byte) dirs[RandomUtil.randomInt(dirs.length)]);
            setState((byte) RandomUtil.randomInt(2));
        }
        if (RandomUtil.randomDouble() < ENEMY_FIRE_PERCENT) super.fire();
    }
}

/**
 * 子弹
 */
@Getter
@Setter
class Bullet {
    public static final byte RADIUS = 4;

    private int x, y;
    // private int atk = RandomUtil.randomInt(Tank.DEFAULT_HP >> 1, Tank.DEFAULT_HP << 1);
    private Color color;
    private byte dir;
    private boolean visible = true;
    private byte spdOff = 2;
    private int speed = Tank.DEFAULT_SPEED + spdOff;

    public Bullet() {
    }

    public Bullet rebuild(int x, int y, byte dir, Color color) {
        this.x = x;
        this.y = y;
        this.dir = dir;
        this.color = color;
        this.visible = true;
        preX = x;
        preY = y;
        return this;
    }

    public void draw(Graphics g) {
        g.setColor(color);
        g.fillOval(x - RADIUS, y - RADIUS, RADIUS << 1, RADIUS << 1);
        move();
    }

    private int preX, preY;

    private void move() {
        switch (dir) {
            case DIR_UP:
                y -= speed;
                break;
            case DIR_DOWN:
                y += speed;
                break;
            case DIR_LEFT:
                x -= speed;
                break;
            case DIR_RIGHT:
                x += speed;
                break;
        }
        if (x < 0 || x > FRAME_WIDTH || y < 0 || y > FRAME_HEIGHT) visible = false;
    }

    private final Rectangle rectangle = new Rectangle();

    public Rectangle getRect() {
        // return new Rectangle(x - RADIUS, y - RADIUS, RADIUS << 1, RADIUS << 1);
        rectangle.x = x - RADIUS;
        rectangle.y = y - RADIUS;
        rectangle.width = RADIUS << 1;
        rectangle.height = RADIUS << 1;
        return rectangle;
    }
}

/**
 * 爆炸
 */
class Boom {
    private static final Image[] IMAGES = new Image[16];

    static {
        for (int i = 0; i < IMAGES.length; i++) {
            IMAGES[i] = getImage("/static/e" + (i + 1) + ".gif");
        }
    }

    private int x;
    private int y;
    private int life;

    public Boom rebuild(int x, int y) {
        this.x = x;
        this.y = y;
        this.life = 0;
//        this.tick = 0;
        return this;
    }

//    private int tick = 0;

    public void draw(Graphics g) {
        if (life < IMAGES.length) {
            if (life == 0) playBomb();
            g.drawImage(IMAGES[life++], x - Tank.RADIUS - 5, y - Tank.RADIUS - 5, null);
            // if (tick++ % 2 == 0) life++;
        } else {
            GameFrame.BOOM_POOL.ret(this);
            GameFrame.BOOM_LIST.remove(this);
        }
    }
}
