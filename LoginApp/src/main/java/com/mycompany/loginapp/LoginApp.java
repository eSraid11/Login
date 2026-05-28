/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.loginapp;

/**
 *
 * @author Bryant
 */
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

/**
 */
public class LoginApp {

    public static void main(String[] args) {
        InMemoryStore.init();
        EventQueue.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}

/***********************  ALMACÉN EN MEMORIA  **********************/
class InMemoryStore {
    static final List<User> USERS = new ArrayList<>();

    static void init() {
        if (USERS.isEmpty()) {
            USERS.add(new User("admin", Crypto.hash("admin"), true));
        }
    }

    static User find(String username) {
        return USERS.stream()
                .filter(u -> u.username.equals(username))
                .findFirst()
                .orElse(null);
    }

    static void save(User u) {
        User existing = find(u.username);
        if (existing == null) {
            USERS.add(u);
        } else {
            existing.passwordHash = u.passwordHash;
            existing.admin = u.admin;
        }
    }
}

/*************************  ENCRIPTACIÓN  *************************/
class Crypto {
    static String hash(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(plain.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}

/*************************  MODELOS  *************************/
class User {
    final String username;
    String passwordHash;
    boolean admin;
    final List<GalleryItem> gallery = new ArrayList<>();

    User(String u, String hash, boolean admin) {
        this.username = u;
        this.passwordHash = hash;
        this.admin = admin;
    }
}

class GalleryItem {
    final File file;
    final String description;

    GalleryItem(File f, String d) {
        file = f;
        description = d;
    }
}

/***************************  LOGIN  *****************************/
class LoginFrame extends JFrame {
    private final JTextField userField = new JTextField(15);
    private final JPasswordField passField = new JPasswordField(15);

    LoginFrame() {
        super("Login");
        build();
    }

    private void build() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;

        g.gridx = 0; g.gridy = 0;              p.add(new JLabel("Usuario:"), g);
        g.gridx = 1;                            p.add(userField, g);
        g.gridx = 0; g.gridy = 1;              p.add(new JLabel("Contraseña:"), g);
        g.gridx = 1;                            p.add(passField, g);
        g.gridx = 0; g.gridy = 2; g.gridwidth = 2;
        JButton login = new JButton("Ingresar");
        login.addActionListener(this::onLogin);
        p.add(login, g);

        setContentPane(p);
        pack();
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    /**
     * Limpia los campos de texto antes de mostrarse
     * (útil cuando se regresa desde MainFrame por cerrar sesión).
     */
    public void clearFields() {
        userField.setText("");
        passField.setText("");
    }

    private void onLogin(ActionEvent e) {
        String u = userField.getText().trim();
        String p = new String(passField.getPassword());
        User user = InMemoryStore.find(u);
        if (user != null && user.passwordHash.equals(Crypto.hash(p))) {
            setVisible(false);
            new MainFrame(user, this).setVisible(true);
        } else {
            JOptionPane.showMessageDialog(this, "Credenciales incorrectas", "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}


class MainFrame extends JFrame {

   
    MainFrame(User user, LoginFrame loginFrame) {
        super("Sistema – " + user.username);

    
        JButton logoutBtn = new JButton("Cerrar Sesión");
        logoutBtn.addActionListener(e -> {
            dispose();                 
            loginFrame.clearFields();
            loginFrame.setVisible(true); 
        });

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        topBar.add(logoutBtn);

        // Pestañas
        JTabbedPane tabs = new JTabbedPane();
        tabs.add("Galería", new GalleryPanel(user));
        if (user.admin) tabs.add("Usuarios", new UserAdminPanel());

        setLayout(new BorderLayout());
        add(topBar, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        setSize(800, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }
}

/***********************  PANEL GALERÍA  **************************/
class GalleryPanel extends JPanel {
    private static final int MAX = 5;
    private final User user;
    private final JPanel thumbs = new JPanel(new WrapLayout(FlowLayout.LEFT, 10, 10));

    GalleryPanel(User u) {
        super(new BorderLayout());
        user = u;
        JButton add = new JButton("Añadir imagen");
        add.addActionListener(this::addImage);
        add(add, BorderLayout.NORTH);
        add(new JScrollPane(thumbs), BorderLayout.CENTER);
        refresh();
    }

    private void refresh() {
        thumbs.removeAll();
        for (GalleryItem gi : user.gallery) {
            thumbs.add(makeThumbCard(gi));
        }
        revalidate();
        repaint();
    }

    private void addImage(ActionEvent e) {
        if (user.gallery.size() >= MAX) {
            JOptionPane.showMessageDialog(this, "Máximo de " + MAX + " imágenes alcanzado");
            return;
        }
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File img = fc.getSelectedFile();
            String desc = JOptionPane.showInputDialog(this, "Descripción de la imagen:");
            if (desc == null) return; // cancelado
            user.gallery.add(new GalleryItem(img, desc));
            refresh();
        }
    }

  
    private JPanel makeThumbCard(GalleryItem gi) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY, 1));

        // Miniatura
        ImageIcon icon = new ImageIcon(gi.file.getAbsolutePath());
        Image scaled = icon.getImage().getScaledInstance(120, 90, Image.SCALE_SMOOTH);
        JLabel imgLabel = new JLabel(new ImageIcon(scaled));
        imgLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Descripción (máx. 18 caracteres visibles; el resto se ve en tooltip)
        String display = gi.description.length() > 18
                ? gi.description.substring(0, 15) + "..."
                : gi.description;
        JLabel descLabel = new JLabel(display, SwingConstants.CENTER);
        descLabel.setFont(descLabel.getFont().deriveFont(11f));
        descLabel.setForeground(Color.DARK_GRAY);
        descLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        descLabel.setBorder(BorderFactory.createEmptyBorder(3, 4, 4, 4));

        card.setToolTipText(gi.description);

        card.add(imgLabel);
        card.add(descLabel);

        card.setPreferredSize(new Dimension(130, 125));
        card.setMaximumSize(new Dimension(130, 125));
        return card;
    }
}


class WrapLayout extends FlowLayout {
    WrapLayout(int align, int hgap, int vgap) {
        super(align, hgap, vgap);
    }

    @Override
    public Dimension preferredLayoutSize(Container target) {
        return layoutSize(target, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container target) {
        return layoutSize(target, false);
    }

    private Dimension layoutSize(Container target, boolean preferred) {
        synchronized (target.getTreeLock()) {
            int targetWidth = target.getSize().width;
            if (targetWidth == 0) targetWidth = Integer.MAX_VALUE;

            int hgap = getHgap();
            int vgap = getVgap();
            Insets insets = target.getInsets();
            int maxWidth = targetWidth - (insets.left + insets.right + hgap * 2);

            Dimension dim = new Dimension(0, 0);
            int rowWidth = 0;
            int rowHeight = 0;

            for (int i = 0; i < target.getComponentCount(); i++) {
                Component m = target.getComponent(i);
                if (m.isVisible()) {
                    Dimension d = preferred ? m.getPreferredSize() : m.getMinimumSize();
                    if (rowWidth + d.width > maxWidth) {
                        dim.height += rowHeight + vgap;
                        rowWidth = 0;
                        rowHeight = 0;
                    }
                    rowWidth += d.width + hgap;
                    rowHeight = Math.max(rowHeight, d.height);
                }
            }
            dim.height += rowHeight + vgap * 2 + insets.top + insets.bottom;
            dim.width = maxWidth;
            return dim;
        }
    }
}

/***********************  ADMIN USUARIOS  *************************/
class UserAdminPanel extends JPanel {
    private final JList<String> list = new JList<>();

    UserAdminPanel() {
        super(new BorderLayout());
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        refreshList();
        add(new JScrollPane(list), BorderLayout.CENTER);

        JButton addBtn = new JButton("Nuevo / Modificar");
        addBtn.addActionListener(e -> addOrEdit());
        add(addBtn, BorderLayout.SOUTH);
    }

    private void refreshList() {
        List<String> names = InMemoryStore.USERS.stream()
                .map(u -> u.username + (u.admin ? " (admin)" : ""))
                .collect(Collectors.toList());
        list.setListData(names.toArray(new String[0]));
    }

    private void addOrEdit() {
        JPanel p = new JPanel(new GridLayout(0, 2, 4, 4));
        JTextField userField = new JTextField();
        JPasswordField passField = new JPasswordField();
        JCheckBox adminChk = new JCheckBox("Admin");
        p.add(new JLabel("Usuario:"));    p.add(userField);
        p.add(new JLabel("Contraseña:")); p.add(passField);
        p.add(new JLabel());               p.add(adminChk);

        int op = JOptionPane.showConfirmDialog(this, p, "Crear / Modificar",
                JOptionPane.OK_CANCEL_OPTION);
        if (op == JOptionPane.OK_OPTION) {
            String u = userField.getText().trim();
            String pw = new String(passField.getPassword());
            if (u.isEmpty() || pw.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Usuario y contraseña requeridos");
                return;
            }
            InMemoryStore.save(new User(u, Crypto.hash(pw), adminChk.isSelected()));
            refreshList();
        }
    }
}