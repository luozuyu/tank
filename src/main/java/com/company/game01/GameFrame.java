package com.company.game01;

import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.RandomUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static com.company.game01.GameUtil.*;

public class GameFrame extends JFrame {
    private final JPanel backgroundLayer = new BackgroundLayer();      // 背景双缓冲
    private final Tank heroTank1 = new Tank();                         // 我方坦克1
    private final Tank heroTank2 = new Tank();                         // 我方坦克2
    private final List<Tank> tanks = new ArrayList<>(6);   // 所有坦克
    private GameMap gameMap;                                           // 游戏地图
    private byte bornCount;                                            // 记录坦克诞生总数
    private short hitCount;                                            // 记录击中的敌方坦克总数
    private byte menuIndex;                                            // 选中的菜单
    private final String[] menus = {"开始游戏", "联机模式", "游戏帮助", "关于游戏", "退出游戏"};
    private byte level = 1;                                            // 记录当前关卡
    static byte gameState;                                             // 记录游戏状态
    // 敌方坦克对象池
    private final ObjectPool<EnemyTank> enemyTankPool = new ObjectPool<>(EnemyTank::new, ENEMY_BORN_COUNT, 20);
    // 坦克爆炸对象池
    static final ObjectPool<Boom> BOOM_POOL = new ObjectPool<>(Boom::new, 3, 5);
    static final List<Boom> BOOM_LIST = new ArrayList<>(5); // 爆炸
    // 游戏线程池（界面刷新、坦克创建、游戏状态变更等）
    static final ScheduledExecutorService EXECUTOR_SERVICE = Executors.newScheduledThreadPool(2);

    // volatile boolean notPause = true; // 暂停游戏

    public GameFrame() {
        initFrame();
        initEvent();                            // 60fps if (notPause) super.repaint();
        EXECUTOR_SERVICE.scheduleAtFixedRate(super::repaint, 0, 1000 / 60, TimeUnit.MILLISECONDS);
    }

    private void newGame() {
        if (gameState == GAME_STATE_RUN) { // 开始游戏
            heroTank1.rebuild(FRAME_WIDTH / 2 - (Tank.RADIUS << 2), FRAME_HEIGHT - Tank.RADIUS - TOP, DIR_UP);
            heroTank2.rebuild(FRAME_WIDTH / 2 + (Tank.RADIUS << 2), FRAME_HEIGHT - Tank.RADIUS - TOP, DIR_UP);
        } else if (gameState == GAME_STATE_RESUME) {
            if (heroTank1.isVisible()) {
                heroTank1.rebuild(FRAME_WIDTH / 2 - (Tank.RADIUS << 2), FRAME_HEIGHT - Tank.RADIUS - TOP, DIR_UP);
            }
            if (heroTank2.isVisible()) {
                heroTank2.rebuild(FRAME_WIDTH / 2 + (Tank.RADIUS << 2), FRAME_HEIGHT - Tank.RADIUS - TOP, DIR_UP);
            }
        }

        gameMap = new GameMap(level);
        if (bornCount == 0) {
            EXECUTOR_SERVICE.scheduleWithFixedDelay(() -> { // 创建坦克
                if (bornCount < gameMap.getEnemyCount() && (heroTank1.isVisible() || heroTank2.isVisible())) {
                    // 控制敌方，最大生产坦克数为4
                    int size = heroTank1.isVisible() && heroTank2.isVisible() ? ENEMY_BORN_COUNT + 2 : ENEMY_BORN_COUNT + 1;
                    if (tanks.size() < size) initTank();
                }
            }, 0, 500, TimeUnit.MILLISECONDS);

            EXECUTOR_SERVICE.scheduleWithFixedDelay(() -> { // 自动回血
                for (Tank tank : tanks) {
                    if (tank instanceof EnemyTank && tank.getHp() < Tank.DEFAULT_HP) tank.setHp(tank.getHp() + 20);
                }
            }, 0, 1000, TimeUnit.MILLISECONDS);
        }
        bornCount = 0;
        hitCount = 0;
        tanks.clear();
        tanks.add(heroTank1);
        tanks.add(heroTank2);
    }

    private final int y = TOP + Tank.RADIUS + Tank.BloodBar.HEIGHT * 6;

    private void initTank() {
        ThreadUtil.sleep(ENEMY_BORN_INTERVAL);
        int x;
        int[] born_x = {Tank.RADIUS, FRAME_WIDTH - Tank.RADIUS >> 1, FRAME_WIDTH - Tank.RADIUS};
        do { // 处理坦克出生重叠
            x = born_x[RandomUtil.randomInt(born_x.length)];
        } while (isBornTouch(tanks, x, y));
        tanks.add(enemyTankPool.get().rebuild(x, y, DIR_DOWN));
        bornCount++;
    }

    private void drawRun(Graphics g) {
        gameMap.draw(g); // 绘制地图

        if (heroTank1.isVisible()) heroTank1.draw(g);
        else tanks.remove(heroTank1);
        if (heroTank2.isVisible()) heroTank2.draw(g);
        else tanks.remove(heroTank2);

        for (int i = tanks.size() - 1; i >= 0; i--) {
            Tank tank = tanks.get(i);   // 遍历坦克集合
            if (tank instanceof EnemyTank) {
                if (tank.isVisible()) {
                    tank.draw(g); // 绘制敌方坦克
                    for (int j = 0; j < tank.getBullets().size(); j++) { // 判断是否击中，我方坦克
                        Bullet bullet = tank.getBullets().get(j);
                        if (heroTank1.isVisible() && isHit(bullet, heroTank1)) {
                            BOOM_LIST.add(BOOM_POOL.get().rebuild(heroTank1.getX(), heroTank1.getY()));
                        } else if (heroTank2.isVisible() && isHit(bullet, heroTank2)) {
                            BOOM_LIST.add(BOOM_POOL.get().rebuild(heroTank2.getX(), heroTank2.getY()));
                        }
                    }
                    // 判断敌方坦克，是否被我方击中
                    for (int j = 0; heroTank1.isVisible() && j < heroTank1.getBullets().size(); j++) {
                        Bullet bullet = heroTank1.getBullets().get(j);
                        if (isHit(bullet, tank)) {
                            BOOM_LIST.add(BOOM_POOL.get().rebuild(tank.getX(), tank.getY()));
                        }
                    }
                    for (int j = 0; heroTank2.isVisible() && j < heroTank2.getBullets().size(); j++) {
                        Bullet bullet = heroTank2.getBullets().get(j);
                        if (isHit(bullet, tank)) {
                            BOOM_LIST.add(BOOM_POOL.get().rebuild(tank.getX(), tank.getY()));
                        }
                    }
                } else {
                    tanks.remove(tank);
                    enemyTankPool.ret((EnemyTank) tank);
                }
            }

            // 处理地图相关
            gameMap.isHitTiles(tank.getBullets());
            gameMap.isCollideTank(tank);

            // 处理坦克重叠
            isTouch(tanks, tank);
        }

        // 绘制草地元素
        gameMap.drawCover(g);

        // 绘制爆炸效果
        for (int i = BOOM_LIST.size() - 1; i >= 0; i--) {
            BOOM_LIST.get(i).draw(g);
        }
    }

    private void drawMenu(Graphics g) {
        int x = FRAME_WIDTH - 50 >> 1; // menu_x = (frame_with - font_with) / 2
        int y = FRAME_HEIGHT / 3;
        int dis = 30;
        g.setColor(Color.WHITE);
        for (int i = 0; i < menus.length; i++) {
            if (menuIndex == i) g.setColor(Color.RED);
            else g.setColor(Color.WHITE);
            g.drawString(menus[i], x, y + (dis * i));
        }
    }

    private final Image image = getImage("/static/over.gif");

    private void drawEnd(Graphics g) {
        int imgW = 417;
        int imgH = 406;
        g.drawImage(image, FRAME_WIDTH - imgW >> 1, FRAME_HEIGHT - imgH >> 1, null);
        g.setColor(Color.WHITE);
        g.drawString("ESC键退出游戏", 10, FRAME_HEIGHT - 10 - TOP);
        g.drawString("ENTER键继续游戏", FRAME_WIDTH - 115, FRAME_HEIGHT - 10 - TOP);
        Color color;
        String tip;
        if (gameState == GAME_STATE_LOST) {
            color = Color.RED;
            tip = "过关失败";
        } else {
            color = Color.GREEN;
            tip = "过关成功";
        }
        g.setColor(color);
        g.drawString(tip, FRAME_WIDTH / 2 - 30, 50);
    }

    private boolean isHit(Bullet bullet, Tank tank) {
        // boolean touch = isTouch(tank.getX(), tank.getY(), Tank.RADIUS, bullet.getX(), bullet.getY());
        boolean touch = bullet.getRect().intersects(tank.getRect());
        if (touch) {
            bullet.setVisible(false);
            int dist;
            if (bullet.getDir() == DIR_UP || bullet.getDir() == DIR_DOWN)
                dist = Math.abs(tank.getY() - bullet.getPreY()) * Tank.DEFAULT_HP / FRAME_HEIGHT;
            else
                dist = Math.abs(tank.getX() - bullet.getPreX()) * Tank.DEFAULT_HP / FRAME_WIDTH;
            dist = Tank.DEFAULT_HP - dist + 40;
            int hp = tank.getHp() - dist;
            if (hp > 0) {
                tank.setHp(hp);
            } else {
                tank.setVisible(false);
                tank.setState(Tank.STATE_DIE);
                if (!(tank instanceof EnemyTank)) {
                    if (heroTank1.isVisible() || heroTank2.isVisible()) return true;
                    EXECUTOR_SERVICE.schedule(() -> {
                        // 击毁我方所有坦克
                        GameFrame.gameState = GAME_STATE_LOST;
                        level = 1;
                    }, 3, TimeUnit.SECONDS);
                } else {
                    // 击毁最后一辆坦克的逻辑处理
                    if (++hitCount == gameMap.getEnemyCount()) {
                        EXECUTOR_SERVICE.schedule(() -> {
                            GameFrame.gameState = GAME_STATE_PASS;
                            level++;
                        }, 3, TimeUnit.SECONDS);
                    }
                }
            }
        }
        return touch;
    }

    public static int TOP = 0; // 顶部边距

    private void initFrame() {
        backgroundLayer.setBackground(Color.BLACK);
        add(backgroundLayer); // 加入JFrame容器
        setTitle("坦克大战");
        setSize(FRAME_WIDTH, FRAME_HEIGHT);
        setResizable(false);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setBackground(Color.BLACK);
        setVisible(true);
        TOP = getInsets().top;
    }

    private void initEvent() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int keyCode = e.getKeyCode();
                switch (gameState) {
                    case GAME_STATE_MENU:
                        if (keyCode == KeyEvent.VK_UP || keyCode == KeyEvent.VK_W) {
                            if (menuIndex > 0) menuIndex--;
                        } else if (keyCode == KeyEvent.VK_DOWN || keyCode == KeyEvent.VK_S) {
                            if (menuIndex < 4) menuIndex++;
                        } else if (keyCode == KeyEvent.VK_ENTER || keyCode == KeyEvent.VK_SPACE) {
                            gameState = (byte) (menuIndex + 1);
                            if (gameState == GAME_STATE_RUN) {
                                newGame();
                                playStart();
                            } else if (gameState == GAME_STATE_EXIT) {
                                System.exit(0);
                            } else {
                                gameState = GAME_STATE_MENU;
                            }
                        }
                        break;
                    case GAME_STATE_RESUME:
                    case GAME_STATE_RUN:
                        byte dir = -1;
                        if (keyCode == KeyEvent.VK_UP) dir = DIR_UP;
                        else if (keyCode == KeyEvent.VK_DOWN) dir = DIR_DOWN;
                        else if (keyCode == KeyEvent.VK_LEFT) dir = DIR_LEFT;
                        else if (keyCode == KeyEvent.VK_RIGHT) dir = DIR_RIGHT;
                        if (dir != -1) {
                            if (heroTank2.isVisible()) {
                                heroTank2.setDir(dir);
                                heroTank2.setState(Tank.STATE_MOVE);
                                playMove();
                            }
                        }
                        dir = -1;
                        if (keyCode == KeyEvent.VK_W) dir = DIR_UP;
                        else if (keyCode == KeyEvent.VK_S) dir = DIR_DOWN;
                        else if (keyCode == KeyEvent.VK_A) dir = DIR_LEFT;
                        else if (keyCode == KeyEvent.VK_D) dir = DIR_RIGHT;
                        if (dir != -1) {
                            if (heroTank1.isVisible()) {
                                heroTank1.setDir(dir);
                                heroTank1.setState(Tank.STATE_MOVE);
                            }
                        }
                        if (keyCode == KeyEvent.VK_J) {
                            if (heroTank1.isVisible()) {
                                heroTank1.fire();
                                playFire();
                            }
                        }
                        if (keyCode == KeyEvent.VK_X) {
                            if (heroTank2.isVisible()) {
                                heroTank2.fire();
                                playFire();
                            }
                        }
                        break;
                    case GAME_STATE_LOST:
                    case GAME_STATE_PASS:
                        if (keyCode == KeyEvent.VK_ESCAPE) {
                            System.exit(0);
                        } else if (keyCode == KeyEvent.VK_ENTER || keyCode == KeyEvent.VK_SPACE) {
                            if (heroTank1.isVisible() || heroTank2.isVisible()) {
                                gameState = GAME_STATE_RESUME;
                            } else {
                                gameState = GAME_STATE_RUN;
                            }
                            // notPause = true;
                            newGame();
                            playStart();
                        }
                        break;
                }
            }

            @Override // 按键松开
            public void keyReleased(KeyEvent e) {
                if (gameState == GAME_STATE_RUN || gameState == GAME_STATE_RESUME) {
                    int keyCode = e.getKeyCode();
                    if (keyCode == KeyEvent.VK_W || keyCode == KeyEvent.VK_S || keyCode == KeyEvent.VK_A || keyCode == KeyEvent.VK_D) {
                        heroTank1.setState(Tank.STATE_STAND);
                    }
                    if (keyCode == KeyEvent.VK_UP || keyCode == KeyEvent.VK_DOWN || keyCode == KeyEvent.VK_LEFT || keyCode == KeyEvent.VK_RIGHT) {
                        heroTank2.setState(Tank.STATE_STAND);
                    }
                }
            }
        });
    }

    private class BackgroundLayer extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            switch (gameState) {
                case GAME_STATE_MENU:
                    drawMenu(g);
                    break;
                case GAME_STATE_RESUME:
                case GAME_STATE_RUN:
                    drawRun(g);
                    break;
                case GAME_STATE_LOST:
                case GAME_STATE_PASS:
                    drawEnd(g);
                    // EXECUTOR_SERVICE.schedule(() -> { notPause = false; }, 10, TimeUnit.MILLISECONDS);
                    break;
            }
        }
    }
}
