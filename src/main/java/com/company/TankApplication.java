package com.company;

import com.company.game01.GameFrame;

import javax.swing.*;

public class TankApplication {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(GameFrame::new);
    }
}
