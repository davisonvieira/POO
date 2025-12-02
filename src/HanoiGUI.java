import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;


public class HanoiGUI extends JFrame {
    public HanoiGUI() {
        setTitle("Torre de Hanói");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);

        // Pergunta modo
        Object[] opcoes = {"Modo Jogador", "Modo Automático"};
        int modo = JOptionPane.showOptionDialog(
                null,
                "Escolha o modo de execução:",
                "Modo de execução",
                0,
                JOptionPane.PLAIN_MESSAGE,
                null,
                opcoes,
                opcoes[0]
        );

        // Pergunta número de discos (mínimo 4)
        int discos = 6; // padrão
        String s = JOptionPane.showInputDialog(null, "Número de discos (>=4):", String.valueOf(discos));
        try {
            if (s != null) {
                int v = Integer.parseInt(s.trim());
                if (v >= 4) discos = v;
            }
        } catch (Exception ex) {
            // mantém padrão
        }

        HanoiPanel painel = new HanoiPanel(discos, modo == 1);
        add(painel);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);

        // Se modo automático, começa a execução
        if (modo == 1) painel.startAutomaticSolution();
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(HanoiGUI::new);
    }
}

class HanoiPanel extends JPanel implements MouseListener {
    private final int WIDTH = 800;
    private final int HEIGHT = 480;

    private final int towerX[] = new int[3];
    private final int towerY;
    private final int towerWidth = 12;
    private final int baseHeight = 14;

    private final ArrayList<Integer> towers[] = new ArrayList[3];
    private final int totalDisks;

    // desenho
    private final int diskHeight = 20;
    private final int diskMaxWidth = 260;
    private final int diskMinWidth = 60;

    // seleção do jogador
    private Integer selectedDisk = null; // tamanho do disco selecionado
    private int selectedFromTower = -1;

    // automático
    private java.util.List<Move> autoMoves = new ArrayList<>();
    private javax.swing.Timer autoTimer = null;
    private int autoIndex = 0;

    HanoiPanel(int numDisks, boolean autoMode) {
        this.totalDisks = numDisks;
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.WHITE);
        addMouseListener(this);

        // posições das torres
        towerX[0] = 120;
        towerX[1] = 400;
        towerX[2] = 680;
        towerY = 120;

        for (int i = 0; i < 3; i++) towers[i] = new ArrayList<>();

        // Inicializa discos na torre 0, representados por inteiros
        for (int d = totalDisks; d >= 1; d--) towers[0].add(d);

        // Prepara movimentos automáticos se necessário
        if (autoMode) {
            autoMoves = new ArrayList<>();
            solveRecursive(totalDisks, 0, 1, 2, autoMoves);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // desenha base
        g2.setColor(Color.DARK_GRAY);
        g2.fillRect(40, HEIGHT - baseHeight - 40, WIDTH - 80, baseHeight);

        // desenha torres
        for (int i = 0; i < 3; i++) {
            int x = towerX[i];
            int y = towerY;
            g2.setColor(Color.GRAY);
            g2.fillRect(x - towerWidth / 2, y, towerWidth, HEIGHT - y - baseHeight - 40);

            // desenha retângulo de base da torre (sutil)
            g2.setColor(Color.LIGHT_GRAY);
            g2.drawRect(x - 110, HEIGHT - baseHeight - 40 - 10, 220, 10);
        }

        // desenha discos empilhados em cada torre
        for (int i = 0; i < 3; i++) {
            ArrayList<Integer> stack = towers[i];
            for (int j = 0; j < stack.size(); j++) {
                int disk = stack.get(j);
                // j=0 é bottom, queremos desenhar do bottom para top
                int posIndex = j; // bottom index
                drawDiskAt(g2, i, posIndex, disk, false);
            }
        }

        // se há disco selecionado por jogador, desenha ele fora das torres (acima, à esquerda)
        if (selectedDisk != null) {
            drawSelectedDisk(g2);
        }

        // se automático, exibe status
        if (autoTimer != null && autoTimer.isRunning()) {
            g2.setColor(Color.BLACK);
            g2.drawString("Modo Automático - movimento " + (autoIndex + 1) + " / " + autoMoves.size(), 10, 20);
        }
    }

    private void drawDiskAt(Graphics2D g2, int towerIndex, int posFromBottom, int diskSize, boolean highlighted) {
        // posFromBottom 0..n-1
        int xCenter = towerX[towerIndex];
        int yBase = HEIGHT - baseHeight - 40 - (posFromBottom + 1) * diskHeight;

        int w = diskMinWidth + (diskSize - 1) * (diskMaxWidth - diskMinWidth) / (Math.max(1, totalDisks - 1));
        int x = xCenter - w / 2;
        int y = yBase;

        // cor baseada no tamanho (para contraste)
        float hue = (diskSize * 0.618034f) % 1.0f; // pseudo aleatório
        g2.setColor(Color.getHSBColor(hue, 0.6f, 0.9f));
        g2.fillRoundRect(x, y, w, diskHeight - 2, 8, 8);
        g2.setColor(Color.DARK_GRAY);
        g2.drawRoundRect(x, y, w, diskHeight - 2, 8, 8);

        // número do disco
        g2.setColor(Color.BLACK);
        g2.drawString(String.valueOf(diskSize), x + w / 2 - 4, y + diskHeight / 2 + 5);
    }

    private void drawSelectedDisk(Graphics2D g2) {
        // desenha o disco selecionado acima das torres, centralizado na parte superior
        int w = diskMinWidth + (selectedDisk - 1) * (diskMaxWidth - diskMinWidth) / (Math.max(1, totalDisks - 1));
        int x = WIDTH / 2 - w / 2;
        int y = 40;
        float hue = (selectedDisk * 0.618034f) % 1.0f;
        g2.setColor(Color.getHSBColor(hue, 0.6f, 0.9f));
        g2.fillRoundRect(x, y, w, diskHeight - 2, 8, 8);
        g2.setColor(Color.DARK_GRAY);
        g2.drawRoundRect(x, y, w, diskHeight - 2, 8, 8);
        g2.setColor(Color.BLACK);
        g2.drawString(String.valueOf(selectedDisk), x + w / 2 - 4, y + diskHeight / 2 + 5);

        // instrução
        g2.drawString("Disco selecionado (clique em uma torre para colocá-lo)", 10, 20);
    }

    private int towerAtPosition(int mx, int my) {
        // determina qual torre foi clicada (0,1,2) por proximidade no eixo X
        int closest = -1;
        int minDist = Integer.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            int dx = Math.abs(mx - towerX[i]);
            if (dx < minDist) {
                minDist = dx;
                closest = i;
            }
        }
        return closest;
    }

    // MouseListener
    @Override
    public void mouseClicked(MouseEvent e) {
        int tower = towerAtPosition(e.getX(), e.getY());
        if (tower < 0) return;

        // se já existe disco selecionado -> tentar pousar
        if (selectedDisk != null) {
            // verifica regra: não pode pousar sobre disco menor
            ArrayList<Integer> target = towers[tower];
            if (target.isEmpty() || target.get(target.size() - 1) > selectedDisk) {
                // move
                target.add(selectedDisk);
                selectedDisk = null;
                selectedFromTower = -1;
                repaint();
                checkVictory();
            } else {
                // movimento inválido
                Toolkit.getDefaultToolkit().beep();
            }
        } else {
            // não há disco selecionado -> tenta selecionar topo da torre clicada
            ArrayList<Integer> src = towers[tower];
            if (!src.isEmpty()) {
                selectedDisk = src.remove(src.size() - 1);
                selectedFromTower = tower;
                repaint();
            } else {
                // nada para selecionar
                Toolkit.getDefaultToolkit().beep();
            }
        }
    }

    private void checkVictory() {
        // vitória quando a torre do meio contém todos os discos na ordem correta
        ArrayList<Integer> mid = towers[1];
        if (mid.size() == totalDisks) {
            // verificar ordem: bottom..top deve ser totalDisks..1
            boolean ok = true;
            for (int i = 0; i < totalDisks; i++) {
                int expected = totalDisks - i;
                if (mid.get(i) != expected) { ok = false; break; }
            }
            if (ok) {
                String msg = "Parabéns! Você completou a Torre de Hanói.";
                JOptionPane.showMessageDialog(this, msg, "Vitória", JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    // outros métodos do MouseListener (não usados)
    @Override public void mousePressed(MouseEvent e) {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}

    // Gera lista de movimentos com algoritmo recursivo (origem, destino, auxiliar)
    private void solveRecursive(int n, int from, int to, int aux, java.util.List<Move> list) {
        if (n <= 0) return;
        solveRecursive(n - 1, from, aux, to, list);
        list.add(new Move(from, to));
        solveRecursive(n - 1, aux, to, from, list);
    }

    public void startAutomaticSolution() {
        autoIndex = 0;
        if (autoMoves == null || autoMoves.isEmpty()) return;

        // prepara timer para executar movimentos a cada 150ms
        autoTimer = new javax.swing.Timer(150, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (autoIndex >= autoMoves.size()) {
                    autoTimer.stop();
                    autoTimer = null;
                    checkVictory();
                    return;
                }
                Move m = autoMoves.get(autoIndex);
                performAutoMove(m);
                autoIndex++;
                repaint();
            }
        });
        autoTimer.setInitialDelay(300);
        autoTimer.start();
    }

    private void performAutoMove(Move m) {
        // move topo de m.from para m.to
        ArrayList<Integer> src = towers[m.from];
        ArrayList<Integer> dst = towers[m.to];
        if (src.isEmpty()) return; // segurança
        int disk = src.remove(src.size() - 1);
        // normalmente válido; porém verificamos
        if (!dst.isEmpty() && dst.get(dst.size() - 1) < disk) {
            // regra violada, tenta inserir de volta
            src.add(disk);
            return;
        }
        dst.add(disk);
    }

    private static class Move {
        int from, to;
        Move(int f, int t) { from = f; to = t; }
    }
}
