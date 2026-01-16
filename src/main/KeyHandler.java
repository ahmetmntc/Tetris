package main;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

public class KeyHandler implements KeyListener{

	public static boolean upPressed, downPressed, leftPressed, rightPressed, pausePressed, rPressed, hardDropPressed, oPressed;
	
	@Override
	public void keyTyped(KeyEvent e) {		
	}

	@Override
	public void keyPressed(KeyEvent e) {
		
		int code = e.getKeyCode();
		
		if(code == KeyEvent.VK_W || code == KeyEvent.VK_UP) {
			upPressed = true;
		}
		if(code == KeyEvent.VK_A || code == KeyEvent.VK_LEFT) {
			leftPressed = true;
		}
		if(code == KeyEvent.VK_S || code == KeyEvent.VK_DOWN) {
			downPressed = true;
		}
		if(code == KeyEvent.VK_D || code == KeyEvent.VK_RIGHT) {
			rightPressed = true;
		}
		
		if(code == KeyEvent.VK_O) {
			oPressed = true;
		}
		
		if(code == KeyEvent.VK_P) {
			if(pausePressed) {
				pausePressed = false;
			}
			
			else {
				pausePressed = true;
			}
		
		}
		if(code == KeyEvent.VK_R) {
			rPressed = true;
			}
		if(code == KeyEvent.VK_SPACE) {
			hardDropPressed = true;
		}
	}
	

	@Override
	public void keyReleased(KeyEvent e) {
		
		int code = e.getKeyCode();
		if(code == KeyEvent.VK_R) {
			rPressed = false;
		}
		if(code == KeyEvent.VK_SPACE) {
			hardDropPressed = false;
		}
		
		if (code == KeyEvent.VK_O) {
	        oPressed = false;
	    }
	}
	

}
