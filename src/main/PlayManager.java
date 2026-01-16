package main;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;

import mino.Block;
import mino.Mino;
import mino.Mino_Bar;
import mino.Mino_L1;
import mino.Mino_L2;
import mino.Mino_Square;
import mino.Mino_T;
import mino.Mino_Z1;
import mino.Mino_Z2;

public class PlayManager {
	//main play area
	final int WIDHT = 360;
	final int HEIGHT = 600;
	public static int left_x;
	public static int right_x;
	public static int top_y;
	public static int bottom_y;
	public int SOFT_DROP_POINT = 1;
	public int HARD_DROP_POINT = 2;
	
	//Mino
	
	Mino currentMino;
	final int MINO_START_X;
	final int MINO_START_Y;
	Mino nextMino;
	final int NEXTMINO_X;
	final int NEXTMINO_Y;
	public static ArrayList<Block> staticBlocks = new ArrayList<>();
	
	
	//Others
	public static int dropInterval = 45; //	It drops in every 45 frames
	boolean gameOver;
	boolean autoPlay = false;
	boolean aiPlanned;
	int aiTargetDirection;
	int aiTargetX;
	int[] aiBx = new int[4];
	int[] aiBy = new int[4];
	int aiDropSteps;
	boolean aiExecuting;
	int aiDroppedSteps;
	int aiNoProgressFrames;
	int aiLastX, aiLastY, aiLastDir;
	int aiHorizontalBlockedFrames = 0;
	
	//Effect
	boolean effectCounterOn;
	int effectCounter;
	ArrayList<Integer> effectY = new ArrayList<>();
	
	//Score
	int level = 1;
	int lines;
	int score;
	int bestScore;
	
	private static final String BEST_SCORE_FILE = "bestscore.txt";
	
	
	
	public PlayManager() {
		
		//Main play area frame
		left_x = (GamePanel.WIDHT/2) - (WIDHT/2);
		right_x = left_x + WIDHT;
		top_y = 50;
		bottom_y = top_y + HEIGHT;
	
		MINO_START_X = left_x + (WIDHT/2) - Block.SIZE;
		MINO_START_Y = top_y + Block.SIZE;
		
		NEXTMINO_X = right_x +175;
		NEXTMINO_Y = top_y + 500;
		
		//Load best score from file
		loadBestScore();
	
		//Set the starting Mino
		currentMino = pickMino();
		currentMino.setXY(MINO_START_X, MINO_START_Y);
		nextMino = pickMino();
		nextMino.setXY(NEXTMINO_X, NEXTMINO_Y);
		}
	
	private void applyDirectionIgnoringCollision(int dir) {
	    switch (dir) {
	        case 1: currentMino.getDirection1(); break;
	        case 2: currentMino.getDirection2(); break;
	        case 3: currentMino.getDirection3(); break;
	        case 4: currentMino.getDirection4(); break;
	    }
	    currentMino.direction = dir;
	    for (int i = 0; i < 4; i++) {
	        currentMino.b[i].x = currentMino.tempB[i].x;
	        currentMino.b[i].y = currentMino.tempB[i].y;
	    }
	}
	
	
	public void planAutoPlacement() {
		if (currentMino == null) return;
	
		//Save State
		int[] ox = new int[4];
		int[] oy = new int[4];
		for (int i = 0; i < 4; i++) {ox[i] = currentMino.b[i].x; oy[i] = currentMino.b[i].y;
		}
		int odir = currentMino.direction;
		
		double bestScoreVal = -1e18;
		int bestDir = odir;
		int bestX = ox[0];
		
		//Try all 4 directions
		for (int dir = 1; dir <= 4; dir ++) {
			//restore spawn and rotate to dir
			currentMino.setXY(MINO_START_X, MINO_START_Y);
			applyDirectionIgnoringCollision(dir);
		
		//Move to far left
		while (true) {
			currentMino.checkMovementCollision();
			if(currentMino.leftCollision) break;
			for(int i = 0; i < 4; i++) currentMino.b[i].x -= Block.SIZE;
		}
		//Sweep from left to right
		boolean sweep = true;
		while (sweep) {
			int[] sx = new int[4];
			int[] sy = new int[4];		
			for(int i = 0; i < 4; i++) {sx[i] = currentMino.b[i].x; sy[i] = currentMino.b[i].y;}
			int dsteps = 0;
			while(true) {
				currentMino.checkMovementCollision();
				if (currentMino.bottomCollision) break;
				for (int i = 0; i < 4; i++) currentMino.b[i].y += Block.SIZE;	
				dsteps++; 
		}
			//Evaluate
			double val = evaluatePlacement(currentMino.b);
			if(val > bestScoreVal) {
				bestScoreVal = val;
				bestDir = dir;
				bestX = currentMino.b[0].x;
				
				for (int i = 0; i < 4; i++) {
			        aiBx[i] = currentMino.b[i].x;
			        aiBy[i] = currentMino.b[i].y;
			    }
			    aiTargetDirection = dir;
			    aiTargetX = currentMino.b[0].x;
			    aiDropSteps = dsteps;
				
			}
			// Restore y for next horizontal step
			for( int i = 0; i < 4; i++) currentMino.b[i].y = sy[i];
			
			//Step right once if possible, else end sweep
			currentMino.checkMovementCollision();
			if (currentMino.rightCollision) {
				sweep = false;
			}
			else {
				for (int i = 0; i < 4; i++) currentMino.b[i].x += Block.SIZE;
			}
		}	
	}
		
		
	//Restore original mino state
	for (int i = 0; i < 4; i++) { currentMino.b[i].x = ox[i]; currentMino.b[i].y = oy[i]; }
	currentMino.direction = odir;
	
	aiTargetDirection = bestDir;
	aiTargetX = bestX;
	aiPlanned = true;
	}
	
	private void rotateToDirection(int targetDir) {
		// Use Mino's rotation API by calling the matching getter then updateXY
				while (currentMino.direction != targetDir) {
					int next = currentMino.direction % 4 + 1;
					switch (next) {
						case 1: currentMino.getDirection1(); currentMino.updateXY(1); break;
						case 2: currentMino.getDirection2(); currentMino.updateXY(2); break;
						case 3: currentMino.getDirection3(); currentMino.updateXY(3); break;
						case 4: currentMino.getDirection4(); currentMino.updateXY(4); break;
			}
		}
	}
	
	private double evaluatePlacement(Block[] pieceBlocks) {
		int cols = (right_x - left_x) / Block.SIZE;
		int rows = (bottom_y - top_y) / Block.SIZE;
		boolean[][] grid = new boolean[rows][cols];
		// fill from static blocks
		for (int i = 0; i < staticBlocks.size(); i++) {
			int cx = (staticBlocks.get(i).x - left_x) / Block.SIZE;
			int cy = (staticBlocks.get(i).y - top_y) / Block.SIZE;
			if (cy >= 0 && cy < rows && cx >= 0 && cx < cols) grid[cy][cx] = true;
		}
		// add current piece
		for (int i = 0; i < 4; i++) {
			int cx = (pieceBlocks[i].x - left_x) / Block.SIZE;
			int cy = (pieceBlocks[i].y - top_y) / Block.SIZE;
			if (cy >= 0 && cy < rows && cx >= 0 && cx < cols) grid[cy][cx] = true;
		}
		// compute metrics
		int completed = 0;
		for (int r = 0; r < rows; r++) {
			boolean full = true;
			for (int c = 0; c < cols; c++) if (!grid[r][c]) { full = false; break; }
			if (full) completed++;
		}
		int[] heights = new int[cols];
		for (int c = 0; c < cols; c++) {
			heights[c] = 0;
			for (int r = 0; r < rows; r++) {
				if (grid[r][c]) { heights[c] = rows - r; break; }
			}
		}
		int holes = 0;
		for (int c = 0; c < cols; c++) {
			boolean seenBlock = false;
			for (int r = 0; r < rows; r++) {
				if (grid[r][c]) seenBlock = true; else if (seenBlock) holes++;
			}
		}
		int bumpiness = 0;
		for (int c = 0; c < cols - 1; c++) bumpiness += Math.abs(heights[c] - heights[c+1]);
		int aggregateHeight = 0;
		for (int h : heights) aggregateHeight += h;
		
		// weights 
		double wLines = 100.0;
		double wHoles = -80.0;
		double wHeight = -5.0;
		double wBump = -3.0;
		return wLines * completed + wHoles * holes + wHeight * aggregateHeight + wBump * bumpiness;
	}
	
	
	private Mino pickMino() {
		Mino mino = null;
		int i = new Random().nextInt(7);
		
		switch(i) {
		case 0: mino = new Mino_L1(); break;
		case 1: mino = new Mino_L2(); break;
		case 2: mino = new Mino_Square(); break;
		case 3: mino = new Mino_Bar(); break;
		case 4: mino = new Mino_T(); break;
		case 5: mino = new Mino_Z1(); break;
		case 6: mino = new Mino_Z2(); break;
		}
		return mino;
	}
	
	//Load best score from file
		private void loadBestScore() {
			try {
				File file = new File(BEST_SCORE_FILE);
				if (file.exists()) {
					BufferedReader reader = new BufferedReader(new FileReader(file));
					String line = reader.readLine();
					if (line != null) {
						bestScore = Integer.parseInt(line.trim());
					} else {
						bestScore = 0;
					}
					reader.close();
				} else {
					bestScore = 0;
				}
			} catch (IOException | NumberFormatException e) {
				bestScore = 0;
			}
		}
		
		//Save best score to file
		private void saveBestScore() {
			try {
				BufferedWriter writer = new BufferedWriter(new FileWriter(BEST_SCORE_FILE));
				writer.write(String.valueOf(bestScore));
				writer.close();
			} catch (IOException e) {
				System.err.println("Error saving best score: " + e.getMessage());
			}
		}
		
		//Check and update best score
		private void checkBestScore() {
			if (score > bestScore) {
				bestScore = score;
				saveBestScore();
			}
		}
	
	public void resetGame() {
		staticBlocks.clear();

		level = 1;
		lines = 0;
		score = 0;
		dropInterval = 45;

		effectCounterOn = false;
		effectCounter = 0;
		effectY.clear();

		gameOver = false;

		currentMino = pickMino();
		currentMino.setXY(MINO_START_X, MINO_START_Y);
		nextMino = pickMino();
		nextMino.setXY(NEXTMINO_X, NEXTMINO_Y);

		// AI değişkenlerini sıfırla
		aiPlanned = false;
		aiExecuting = false;
		aiNoProgressFrames = 0;
		aiDroppedSteps = 0;
		aiHorizontalBlockedFrames = 0;
	
		KeyHandler.upPressed = false;
		KeyHandler.downPressed = false;
		KeyHandler.leftPressed = false;
		KeyHandler.rightPressed = false;
		KeyHandler.pausePressed = false;
		KeyHandler.rPressed = false;
		
		loadBestScore();
	}
	
    public void update() {
    	
    	if (KeyHandler.oPressed) {
    	    autoPlay = !autoPlay; // AutoPlay aç/kapa
    	    KeyHandler.oPressed = false; // Tek basışlık
    	}
    	
    	if (KeyHandler.rPressed) {
    		checkBestScore();
    		resetGame();
    		KeyHandler.rPressed = false;
    		return;
    	}
    	if (gameOver) {
    		return;
    	}
    	
    	// Check if current mino needs to be made inactive
    	if (currentMino != null && !currentMino.active) {
    		// Handle inactive mino
    		handleInactiveMino();
    		return;
    	}
    	
    	// AutoPlay Logic
    	if (autoPlay && currentMino != null && currentMino.active) {
    	    // Disable deactivating process for AI
    	    currentMino.deactivating = false;
    	    
    	    if (!aiPlanned) {
    	        planAutoPlacement();
    	        aiExecuting = false;
    	        aiDroppedSteps = 0;
    	        aiNoProgressFrames = 0;
    	        aiHorizontalBlockedFrames = 0;
    	    }
    	    
    	    // Progress tracking
    	    int px = currentMino.b[0].x;
    	    int py = currentMino.b[0].y;
    	    int pdir = currentMino.direction;

    	    // 1) Rotate to target direction
    	    if (currentMino.direction != aiTargetDirection) {
    	        int nextDir = currentMino.direction % 4 + 1;
    	        int beforeDir = currentMino.direction;
    	        
    	        // Try normal rotation
    	        switch (nextDir) {
    	            case 1: currentMino.getDirection1(); currentMino.updateXY(1); break;
    	            case 2: currentMino.getDirection2(); currentMino.updateXY(2); break;
    	            case 3: currentMino.getDirection3(); currentMino.updateXY(3); break;
    	            case 4: currentMino.getDirection4(); currentMino.updateXY(4); break;
    	        }

    	        // If couldn't rotate, try wall kick left
    	        if (currentMino.direction == beforeDir) {
    	            currentMino.checkMovementCollision();
    	            if (!currentMino.leftCollision) {
    	                for (int i = 0; i < 4; i++) currentMino.b[i].x -= Block.SIZE;
    	                switch (nextDir) {
    	                    case 1: currentMino.getDirection1(); currentMino.updateXY(1); break;
    	                    case 2: currentMino.getDirection2(); currentMino.updateXY(2); break;
    	                    case 3: currentMino.getDirection3(); currentMino.updateXY(3); break;
    	                    case 4: currentMino.getDirection4(); currentMino.updateXY(4); break;
    	                }
    	                // If still failed, revert position
    	                if (currentMino.direction == beforeDir) {
    	                    for (int i = 0; i < 4; i++) currentMino.b[i].x += Block.SIZE;
    	                }
    	            }
    	        }
    	        
    	        // If still couldn't rotate, try wall kick right
    	        if (currentMino.direction == beforeDir) {
    	            currentMino.checkMovementCollision();
    	            if (!currentMino.rightCollision) {
    	                for (int i = 0; i < 4; i++) currentMino.b[i].x += Block.SIZE;
    	                switch (nextDir) {
    	                    case 1: currentMino.getDirection1(); currentMino.updateXY(1); break;
    	                    case 2: currentMino.getDirection2(); currentMino.updateXY(2); break;
    	                    case 3: currentMino.getDirection3(); currentMino.updateXY(3); break;
    	                    case 4: currentMino.getDirection4(); currentMino.updateXY(4); break;
    	                }
    	                // If still failed, revert position
    	                if (currentMino.direction == beforeDir) {
    	                    for (int i = 0; i < 4; i++) currentMino.b[i].x -= Block.SIZE;
    	                }
    	            }
    	        }
    	        
    	        return; // Only rotate this frame
    	    }

    	    // 2) Move to target X position
    	    if (currentMino.b[0].x != aiTargetX) {
    	        currentMino.checkMovementCollision();
    	        if (currentMino.b[0].x < aiTargetX && !currentMino.rightCollision) {
    	            for (int i = 0; i < 4; i++) currentMino.b[i].x += Block.SIZE;
    	            aiHorizontalBlockedFrames = 0;
    	        } else if (currentMino.b[0].x > aiTargetX && !currentMino.leftCollision) {
    	            for (int i = 0; i < 4; i++) currentMino.b[i].x -= Block.SIZE;
    	            aiHorizontalBlockedFrames = 0;
    	        } else {
    	            // Horizontal movement blocked
    	            aiHorizontalBlockedFrames++;
    	            if (aiHorizontalBlockedFrames > 10) {
    	                // Update target to current X position
    	                aiTargetX = currentMino.b[0].x;
    	                aiHorizontalBlockedFrames = 0;
    	            }
    	        }
    	        return; // Only horizontal movement this frame
    	    }

    	    // 3) Drop down
    	    currentMino.checkMovementCollision();
    	    if (!currentMino.bottomCollision) {
    	        for (int i = 0; i < 4; i++) currentMino.b[i].y += Block.SIZE;
    	        aiDroppedSteps++;
    	        return; // Only drop this frame
    	    }

    	    // 4) Piece landed - calculate score and finish
    	    if (aiDroppedSteps > 0) {
    	        score += aiDroppedSteps * HARD_DROP_POINT;
    	        checkBestScore();
    	    }
    	    
    	    // Progress check - detect if stuck
    	    if (currentMino.b[0].x == px && currentMino.b[0].y == py && currentMino.direction == pdir) {
    	        aiNoProgressFrames++;
    	    } else {
    	        aiNoProgressFrames = 0;
    	    }
    	    
    	    // If stuck for too long, force placement
    	    if (aiNoProgressFrames > 30) {
    	        System.out.println("AI stuck, forcing placement at: " + currentMino.b[0].x + ", " + currentMino.b[0].y);
    	        currentMino.active = false;
    	        aiPlanned = false;
    	        aiExecuting = false;
    	        aiNoProgressFrames = 0;
    	        aiHorizontalBlockedFrames = 0;
    	        return;
    	    }
    	    
    	    // Normal completion - piece has landed
    	    currentMino.active = false;
    	    aiPlanned = false;
    	    aiExecuting = false;
    	    aiNoProgressFrames = 0;
    	    aiHorizontalBlockedFrames = 0;
    	}
    	// Manual Play Logic
    	else if (!autoPlay && currentMino != null && currentMino.active) {
    	    // Manual hard drop
	    	if(KeyHandler.hardDropPressed) {
	    		int dropped = 0;
	    		while (true) {
	    			currentMino.checkMovementCollision();
	    			if(currentMino.bottomCollision) break;
	    			
	    			for(int i = 0; i < 4; i++) {
	    				currentMino.b[i].y += Block.SIZE;
	    			}
	    			dropped++;
	   		}
	    		if(dropped > 0) {
	    			score += dropped * HARD_DROP_POINT * level;
	    			checkBestScore();
	    		}
	    		currentMino.deactivating = false;
	    		currentMino.active = false;
	    		KeyHandler.hardDropPressed = false;
	    		return;
	    	}
	    	
	    	// Handle soft drop score calculation
    		if(currentMino.active) {
    			boolean softRequested = KeyHandler.downPressed;
    			
    			int beforeY = currentMino.b[0].y;
    			currentMino.update(); // Call normal Mino update for manual play
    			int afterY = currentMino.b[0].y;
    			
    			int dy = afterY - beforeY;
    			if(softRequested && dy > 0) {
    				int steps = dy / Block.SIZE;
    				score += steps * SOFT_DROP_POINT * level;
    				checkBestScore();
    			}
    		}
    	}
    }
    
    private void handleInactiveMino() {
    	// Add blocks to static list
		staticBlocks.add(currentMino.b[0]);
		staticBlocks.add(currentMino.b[1]);
		staticBlocks.add(currentMino.b[2]);
		staticBlocks.add(currentMino.b[3]);
		
		// Check if game is over
		if(currentMino.b[0].x == MINO_START_X && currentMino.b[0].y == MINO_START_Y) {
			gameOver = true;
			checkBestScore();
		}
		
		currentMino.deactivating = false;
		
		// Create new piece
		currentMino = nextMino;
		currentMino.setXY(MINO_START_X, MINO_START_Y);
		nextMino = pickMino();
		nextMino.setXY(NEXTMINO_X, NEXTMINO_Y); 
		
		// Reset AI for new piece
		if (autoPlay) {
		    aiPlanned = false;
		    aiExecuting = false;
		    aiNoProgressFrames = 0;
		    aiHorizontalBlockedFrames = 0;
		    aiDroppedSteps = 0;
		}
 
		// Check for line clears
		checkDelete();
    }
    
    private void checkDelete() {
    	
    	int x = left_x;
    	int y = top_y;
    	int blockCount = 0;
    	int lineCount = 0;
    	
    	
    	while(x < right_x && y < bottom_y) {
    		
    		for(int i = 0; i < staticBlocks.size(); i++) {
    			if(staticBlocks.get(i).x == x && staticBlocks.get(i).y == y) {
    				blockCount ++;
    			}
    		}
    		
    		x += Block.SIZE;
    		
    		if(x == right_x) {
    			
    			if (blockCount == 12) {
    				
    				effectCounterOn = true;
    				effectY.add(y);
    				
    				for(int i = staticBlocks.size() - 1; i > -1; i--) {
    					if (staticBlocks.get(i).y == y) {
    						staticBlocks.remove(i);
    					}
    				}
    				
    				lineCount++;
    				lines++;
    				//Drop Speed
    				//If the line score hits a certain number increase the drop speed
    				//1 is the fastest
    				if(lines % 5 == 0 && dropInterval >= 1) {
    					
    					level++;
    					if(dropInterval > 15) {
    						dropInterval -= 15;
    					}
    					else {
    						dropInterval -= 2;
    					}
    				}
    				
    				for(int i = 0; i < staticBlocks.size(); i++) {
    					if(staticBlocks.get(i).y < y) {
    						staticBlocks.get(i).y += Block.SIZE;
    					}
    				}
    			}
    			
    			blockCount = 0; 
    			x = left_x;
    			y += Block.SIZE;
    		}
    	}
    	
    	//Add Score
    	if(lineCount > 0) {
    		int points = 0;
    		
    		switch(lineCount) {
    		case 1: points = 30 * level; break;
    		case 2: points = 90 * level; break;
    		case 3: points = 180 * level; break;
    		case 4: points = 360 * level; break;

    		}
    		score += points;
    		checkBestScore();
    	}
    }
    
	public void draw(Graphics2D g2){
		
		//Play Area Frame
		g2.setColor(Color.white);
		g2.setStroke(new BasicStroke(4f));
		g2.drawRect(left_x-4, top_y-4, WIDHT+8, HEIGHT+8);
		
		//Draw Next Mino Frame
		int x = right_x + 100;
		int y = bottom_y - 200;
		g2.drawRect(x, y, 200, 200);
		g2.setFont(new Font ("Arial", Font.PLAIN, 30));
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.drawString("NEXT", x + 60, y + 50);
		
		//Draw Score Frame
		g2.drawRect(x, top_y, 330, 300);
		x += 15;
		y = top_y + 60;
		g2.drawString("LEVEL: " + level, x, y); y += 50;
		g2.drawString("LINES: " + lines, x, y); y += 50;
		g2.drawString("SCORE: " + score, x, y); y += 50;
		g2.drawString("BEST SCORE: " + bestScore, x, y);
		
		// AutoPlay durumu göster
		if (autoPlay) {
		    g2.setColor(Color.GREEN);
		    g2.drawString("AUTO: ON", x, y + 50);
		} else {
		    g2.setColor(Color.RED);
		    g2.drawString("AUTO: OFF", x, y + 50);
		}
		
		//Draw the currentMino
		if (currentMino != null) {
			currentMino.draw(g2);
		}
		
		// Draw AI ghost target (planned placement)
		if (autoPlay && aiPlanned) {
		    g2.setColor(new Color(255, 255, 255, 60)); // yarı saydam
		    int margin = 2;
		    for (int i = 0; i < 4; i++) {
		        g2.fillRect(aiBx[i] + margin, aiBy[i] + margin,
		                    Block.SIZE - (margin*2), Block.SIZE - (margin*2));
		    }
		}
		
		//Draw the next mino
		nextMino.draw(g2);
		
		//Draw static Blocks
		for(int i = 0; i < staticBlocks.size(); i++) {
			staticBlocks.get(i).draw(g2);
		}
		
		//Draw Effect
		if(effectCounterOn) {
			effectCounter ++;
			
			g2.setColor(Color.red);
			for(int i = 0; i < effectY.size(); i++) {
				g2.fillRect(left_x, effectY.get(i), WIDHT, Block.SIZE);
			}
			if(effectCounter == 10) {
				effectCounterOn = false;
				effectCounter = 0;
				effectY.clear();
			}
		}
		
		
		//Draw Pause, Game Over, Best Score
		g2.setColor(Color.white);
		g2.setFont(g2.getFont().deriveFont(50f));
		if(gameOver) {
			x = left_x + 25;
			y = top_y + 320;
			g2.drawString("GAME OVER", x, y);
			
			g2.setFont(g2.getFont().deriveFont(24f));
			g2.drawString("TAP R TO RESTART", x + 15, y + 50);
		
			//Show if new best score achieved
			if(score >= bestScore && score > 0) {
				g2.setColor(Color.white);
				g2.drawString("NEW BEST SCORE!", x + 15, y + 80);
			}
			
		}
		else if (KeyHandler.pausePressed) {
			x = left_x + 70;
			y = top_y + 320;
			g2.drawString("PAUSED", x, y);
		}
		
		//Draw Game Title
		x = 160;
		y = top_y + 320;
		g2.setColor(Color.white);
		g2.setFont(new Font("Times New Roman", Font.BOLD, 60));
		g2.drawString("Tetris", x, y);
	}
}
