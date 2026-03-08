package com.company.game01;

import cn.hutool.core.util.RandomUtil;
import lombok.SneakyThrows;

import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.awt.*;
import java.io.BufferedInputStream;
import java.util.List;

public class GameUtil {
    public static final int FRAME_WIDTH = 1100; // 1020;
    public static final int FRAME_HEIGHT = 760;

    /*static {
        int width = ScreenUtil.getWidth();
        int height = ScreenUtil.getHeight();
        // 自适应宽度
        int[] arr = {1340, 1260, 1180};
        for (int w : arr) {
            if (width > w) {
                width = w;
            }
        }
    }*/

    public static final byte DIR_UP = 0;
    public static final byte DIR_DOWN = 1;
    public static final byte DIR_LEFT = 2;
    public static final byte DIR_RIGHT = 3;

    public static final byte GAME_STATE_MENU = 0;
    public static final byte GAME_STATE_RUN = 1;
    public static final byte GAME_STATE_ONLINE = 2;
    public static final byte GAME_STATE_HELP = 3;
    public static final byte GAME_STATE_ABOUT = 4;
    public static final byte GAME_STATE_EXIT = 5;
    public static final byte GAME_STATE_LOST = 6;
    public static final byte GAME_STATE_PASS = 7;
    public static final byte GAME_STATE_RESUME = 8;

    /**
     * 产生坦克，最大数
     */
    public static final int ENEMY_BORN_COUNT = 4;
    /**
     * 间隔时间，产生坦克
     */
    public static final int ENEMY_BORN_INTERVAL = 600;
    /**
     * 间隔时间，坦克移动状态
     */
    public static final int ENEMY_AI_INTERVAL = 1500;
    /**
     * 开火概率
     */
    public static final double ENEMY_FIRE_PERCENT = 0.05;

    private static final String[] NAMES = {"行人", "乐园", "花草", "人才", "左手", "目的", "课文", "优点", "年代", "灰尘", "沙子", "小说", "儿女", "难题", "明星", "本子", "彩色", "水珠", "路灯", "把握", "房屋", "心愿", "左边", "新闻", "早点", "市场", "雨点", "细雨", "书房", "毛巾", "画家", "元旦", "绿豆", "本领", "起点", "青菜", "土豆", "总结", "礼貌", "右边", "老虎", "老鼠", "猴子", "树懒", "斑马", "小狗", "狐狸", "狗熊", "黑熊", "大象", "豹子", "麝牛", "狮子", "熊猫", "疣猪", "羚羊", "驯鹿", "考拉", "犀牛", "猞猁", "猩猩", "海牛", "水獭", "海豚", "海象", "刺猬", "袋鼠", "犰狳", "河马", "海豹", "海狮", "蝙蝠", "白虎", "狸猫", "水牛", "山羊", "绵羊", "牦牛", "猿猴", "松鼠", "野猪", "豪猪", "麋鹿", "花豹", "野狼", "灰狼", "蜂猴", "熊猴", "叶猴", "紫貂", "貂熊", "熊狸", "云豹", "雪豹", "黑麂", "野马", "鼷鹿", "坡鹿", "豚鹿", "野牛", "藏羚", "河狸", "驼鹿", "黄羊", "鬣羚", "斑羚", "岩羊", "盘羊", "雪兔"};

    private static final String[] MODIFY = {"可爱", "傻傻", "萌萌", "羞羞", "笨笨", "呆呆", "美丽", "聪明", "伶俐", "狡猾", "胖乎乎", "粉嫩嫩", "白胖胖", "漂亮", "可爱", "聪明", "懂事", "乖巧", "淘气", "淘气", "顽劣", "调皮", "顽皮", "天真", "可爱", "无邪", "单纯", "纯洁", "无暇", "纯真", "稚气", "温润", "好奇"};

    public static String getRandomName() {
        return MODIFY[RandomUtil.randomInt(MODIFY.length)] + NAMES[RandomUtil.randomInt(NAMES.length)];
    }

    public static Color getRandomColor() {
        int red = RandomUtil.randomInt(0, 256);
        int green = RandomUtil.randomInt(0, 256);
        int blue = RandomUtil.randomInt(0, 256);
        return new Color(red, green, blue);
    }

    public static boolean isTouch(int rectX, int rectY, int radius, int pointX, int pointY) {
        int absX = Math.abs(rectX - pointX);
        int absY = Math.abs(rectY - pointY);
        return absX < radius && absY < radius; // return x * x + y * y < radius * radius;
    }

    /**
     * 判断坦克是否重叠
     */
    public static void isTouch(List<Tank> tanks, Tank tank) {
        if (tank.getState() != Tank.STATE_MOVE) return;
        Rectangle rect = tank.getRect();
        for (Tank otherTank : tanks) {
            if (!otherTank.equals(tank) && rect.intersects(otherTank.getRect())) {
                tank.back();
                return;
            }
        }
    }

    /**
     * 判断坦克出生是否重叠
     */
    public static boolean isBornTouch(List<Tank> tanks, int x, int y) {
        Rectangle rect = new Tank(x, y, (byte) 0, null).getRect();
        return tanks.stream().anyMatch(tank -> tank.getRect().intersects(rect));
    }

    @SneakyThrows
    public static Image getImage(String src) {
        // 异步 return Toolkit.getDefaultToolkit().getImage(GameUtil.class.getResource(src));
        return ImageIO.read(GameUtil.class.getResourceAsStream(src));
    }

    public static void playStart() {
        Audio.START_CLIP.setFramePosition(0);
        Audio.START_CLIP.start();
    }

    public static void playMove() {
        if (!Audio.MOVE_CLIP.isRunning()) {
            Audio.MOVE_CLIP.setFramePosition(0);
            Audio.MOVE_CLIP.start();
        }
    }

    public static void stopMove() {
        if (Audio.MOVE_CLIP.isRunning()) {
            Audio.MOVE_CLIP.stop();
        }
    }

    public static void playFire() {
        Audio.playEffect("/static/tank_fire.ogg");
    }

    public static void playBomb() {
        Audio.playEffect("/static/tank_boom.ogg");
    }

    public static void playTest(String src) {
        Audio.playEffect(src);
    }

    private static class Audio {
        private static final Clip START_CLIP = getClip("/static/start.ogg");     // 开始音效
        private static final Clip MOVE_CLIP = getClip("/static/tank_move.wav");  // 移动音效

        static {
            MOVE_CLIP.loop(Clip.LOOP_CONTINUOUSLY);
            MOVE_CLIP.stop();
        }

//        @SneakyThrows
//        private static Clip getClip(String name) {
//            try (AudioInputStream stream = AudioSystem.getAudioInputStream(new BufferedInputStream(Audio.class.getResourceAsStream(name)))) {
//                Clip clip = AudioSystem.getClip();
//                clip.open(stream);
//                return clip;
//            }
//        }

        /**
         * 改进后的通用音效加载方法：支持 OGG/MP3 格式
         */
        @SneakyThrows
        private static Clip getClip(String name) {
            AudioInputStream sourceStream = AudioSystem.getAudioInputStream(new BufferedInputStream(GameUtil.class.getResourceAsStream(name)));
            AudioFormat baseFormat = sourceStream.getFormat();

            // 1. 检查是否需要转换：如果已经是标准 PCM 格式，直接使用
            AudioInputStream finalStream;
            if (baseFormat.getEncoding() == AudioFormat.Encoding.PCM_SIGNED
                    || baseFormat.getEncoding() == AudioFormat.Encoding.PCM_UNSIGNED) {
                finalStream = sourceStream;
            } else {
                // 2. 如果是 OGG 或 MP3，则定义目标 PCM 格式进行解码
                AudioFormat targetFormat = new AudioFormat(
                        AudioFormat.Encoding.PCM_SIGNED,
                        baseFormat.getSampleRate(),
                        16,
                        baseFormat.getChannels(),
                        baseFormat.getChannels() * 2,
                        baseFormat.getSampleRate(),
                        false
                );
                // 执行转换逻辑
                finalStream = AudioSystem.getAudioInputStream(targetFormat, sourceStream);
            }

            // 3. 打开 Clip 播放
            Clip clip = AudioSystem.getClip();
            clip.open(finalStream);

            // 注意：这里不需要手动 close finalStream，因为 Clip.open 会将其读取完毕。
            // 但在某些严谨的资源管理中，建议监听 LineEvent 来关闭资源。
            return clip;
        }

        /**
         * 改进后的通用音效播放方法：支持重叠播放
         */
        private static void playEffect(String path) {
            // 开启新线程播放，避免由于加载音频导致的瞬间掉帧
            GameFrame.EXECUTOR_SERVICE.execute(() -> {
                // 每次播放都打开一个新的流，这样声音可以重叠
                Clip clip = getClip(path);
                clip.start();
                // 监听播放结束，自动释放该 Clip 占用的系统资源
                clip.addLineListener(event -> {
                    if (event.getType() == javax.sound.sampled.LineEvent.Type.STOP) {
                        clip.close();
                    }
                });
            });
        }
    }
}
