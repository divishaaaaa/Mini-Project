import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

class Item {
    private final String id;
    private final String name;
    private final double price;

    public Item(String name, double price) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.price = price;
    }

    public String getName() { return name; }
    public double getPrice() { return price; }

    @Override
    public String toString() {
        return String.format("%s (%.2f ₹)", name, price);
    }
}

class CartItem {
    private final Item item;
    private int quantity;

    public CartItem(Item item, int quantity) {
        this.item = item;
        this.quantity = quantity;
    }

    public Item getItem() { return item; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public double getTotalPrice() {
        return item.getPrice() * quantity;
    }
}


class StoreService {
    private final Map<String, Item> inventory = new HashMap<>();
    private final List<CartItem> cartItems = new ArrayList<>();

    public StoreService() {
        inventory.put("Apple", new Item("Apple", 150.00));
        inventory.put("Banana", new Item("Banana", 50.00));
        inventory.put("Milk (1L)", new Item("Milk (1L)", 65.00));
        inventory.put("Bread", new Item("Bread", 45.00));
        inventory.put("Cheese (Block)", new Item("Cheese (Block)", 320.00));
        inventory.put("Eggs (Dozen)", new Item("Eggs (Dozen)", 95.00));
        inventory.put("Soda (Can)", new Item("Soda (Can)", 40.00));
        inventory.put("Yogurt (Cup)", new Item("Yogurt (Cup)", 35.00));
    }

    public List<Item> getAllItems() {
        return new ArrayList<>(inventory.values());
    }

    public List<CartItem> getCartItems() {
        return cartItems;
    }

    public void addItemToCart(Item item, int quantity) {
        for (CartItem cartItem : cartItems) {
            if (cartItem.getItem().getName().equals(item.getName())) {
                cartItem.setQuantity(cartItem.getQuantity() + quantity);
                return;
            }
        }
        cartItems.add(new CartItem(item, quantity));
    }

    public double calculateSubtotal() {
        double total = 0;
        for (CartItem item : cartItems) {
            total += item.getTotalPrice();
        }
        return total;
    }

    public void clearCart() {
        cartItems.clear();
    }
}

class BillGenerator {
    private static final DecimalFormat DF = new DecimalFormat("#.00");

    public String generateBillText(List<CartItem> items) {
        if (items.isEmpty()) {
            return "Cart is empty. Cannot generate bill.";
        }

        StringBuilder sb = new StringBuilder();
        double subtotal = 0;
        for (CartItem ci : items) {
            subtotal += ci.getTotalPrice();
        }
        
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        sb.append("========================================\n");
        sb.append("       GROCERY BILL RECEIPT\n");
        sb.append("========================================\n");
        sb.append("Date: ").append(now.format(dateFormat)).append("\n");
        sb.append("----------------------------------------\n");
        sb.append(String.format("%-15s %5s %8s %8s\n", "ITEM", "QTY", "PRICE", "TOTAL"));
        sb.append("----------------------------------------\n");

        for (CartItem ci : items) {
            sb.append(String.format("%-15s %5d %8s %8s\n",
                    ci.getItem().getName(), 
                    ci.getQuantity(), 
                    DF.format(ci.getItem().getPrice()), 
                    DF.format(ci.getTotalPrice())));
        }

        sb.append("----------------------------------------\n");
        
        double taxRate = 0.10;
        double taxAmount = subtotal * taxRate;
        double totalDue = subtotal + taxAmount;
        
        sb.append(String.format("SUBTOTAL: %28s ₹\n", DF.format(subtotal)));
        sb.append(String.format("TAX (10%%): %28s ₹\n", DF.format(taxAmount)));
        sb.append(String.format("GRAND TOTAL: %25s ₹\n", DF.format(totalDue)));
        sb.append("========================================\n");
        sb.append("       THANK YOU FOR SHOPPING!\n");
        sb.append("========================================\n");

        return sb.toString();
    }

    public void saveBillToFile(String billText) throws IOException {
        String filename = "bill_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt";
        
        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            writer.print(billText);
        } catch (IOException e) {
            throw new IOException("Error saving bill to file: " + e.getMessage());
        }
    }
}


public class SCART extends JFrame {
    private final StoreService storeService = new StoreService();
    private final BillGenerator billGenerator = new BillGenerator();
    private final DecimalFormat DF = new DecimalFormat("#.00");

    private JList<Item> itemList;
    private DefaultListModel<Item> itemModel;
    private JTextArea cartDisplay;
    private JLabel totalLabel;
    private JTextField quantityField;

    public SCART() {
        super("Online Shopping Cart & Billing System");
        
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Use default if system L&F fails
        }
        
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 550);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(SystemColor.control); 

        JPanel inventoryPanel = createInventoryPanel();
        add(inventoryPanel, BorderLayout.WEST);

        JPanel actionPanel = createActionPanel();
        add(actionPanel, BorderLayout.CENTER);

        JPanel cartPanel = createCartPanel();
        add(cartPanel, BorderLayout.EAST);

        JPanel totalBillPanel = createTotalBillPanel();
        add(totalBillPanel, BorderLayout.SOUTH);

        ((JComponent) getContentPane()).setBorder(new EmptyBorder(10, 10, 10, 10));

        updateCartDisplay();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private JPanel createInventoryPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setPreferredSize(new Dimension(250, 400));
        panel.setBorder(BorderFactory.createTitledBorder("1. Available Items (Price in ₹)"));
        
        itemModel = new DefaultListModel<>();
        for (Item item : storeService.getAllItems()) {
            itemModel.addElement(item);
        }

        itemList = new JList<>(itemModel);
        itemList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        
        itemList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Item) {
                    Item item = (Item) value;
                    setText(String.format("%s — ₹%.2f", item.getName(), item.getPrice()));
                }
                return this;
            }
        });
        
        JScrollPane scrollPane = new JScrollPane(itemList);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createActionPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("2. Add to Cart"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel qtyLabel = new JLabel("Enter Quantity:");
        gbc.gridx = 0; gbc.gridy = 0; gbc.anchor = GridBagConstraints.EAST;
        panel.add(qtyLabel, gbc);

        quantityField = new JTextField("1", 5);
        gbc.gridx = 1; gbc.gridy = 0; gbc.anchor = GridBagConstraints.WEST;
        panel.add(quantityField, gbc);

        JButton addButton = new JButton("Add Item to Cart");
        addButton.addActionListener(this::addItemToCart);
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2;
        panel.add(addButton, gbc);

        return panel;
    }

    private JPanel createCartPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setPreferredSize(new Dimension(300, 400));
        panel.setBorder(BorderFactory.createTitledBorder("3. Shopping Cart (Summary)"));

        cartDisplay = new JTextArea();
        cartDisplay.setEditable(false);
        cartDisplay.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        
        panel.add(new JScrollPane(cartDisplay), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createTotalBillPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));
        panel.setBackground(SystemColor.control);

        totalLabel = new JLabel("Cart Total: ₹0.00 (Incl. Tax)");
        totalLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        totalLabel.setForeground(Color.BLACK);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonPanel.setBackground(SystemColor.control);
        
        JButton clearButton = new JButton("Clear Cart");
        clearButton.addActionListener(e -> clearCart());
        buttonPanel.add(clearButton);

        JButton billButton = new JButton("Checkout");
        billButton.addActionListener(this::generateBill);
        buttonPanel.add(billButton);

        panel.add(totalLabel, BorderLayout.WEST);
        panel.add(buttonPanel, BorderLayout.EAST);
        
        return panel;
    }
    
    private void addItemToCart(ActionEvent e) {
        Item selectedItem = itemList.getSelectedValue();
        if (selectedItem == null) {
            JOptionPane.showMessageDialog(this, "Please select an item from the list.", "Selection Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int quantity = 0;
        try {
            quantity = Integer.parseInt(quantityField.getText().trim());
            if (quantity <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid positive number for quantity.", "Input Error", JOptionPane.ERROR_MESSAGE);
            quantityField.setText("1");
            return;
        }

        storeService.addItemToCart(selectedItem, quantity);
        updateCartDisplay();
        quantityField.setText("1");
    }
    
    private void updateCartDisplay() {
        cartDisplay.setText(String.format("%-20s %5s %10s\n", "Item", "Qty", "Total (₹)") +
                            "--------------------------------------\n");

        double subtotal = storeService.calculateSubtotal();
        for (CartItem ci : storeService.getCartItems()) {
            cartDisplay.append(String.format("%-20s %5d %10s\n",
                    ci.getItem().getName(), ci.getQuantity(), DF.format(ci.getTotalPrice())));
        }
        
        double totalDue = subtotal * 1.10;
        totalLabel.setText("Cart Total: ₹" + DF.format(totalDue) + " (Incl. Tax)");
    }

    private void clearCart() {
        storeService.clearCart();
        updateCartDisplay();
        JOptionPane.showMessageDialog(this, "Cart cleared. Start a new transaction.", "Cart Cleared", JOptionPane.INFORMATION_MESSAGE);
    }

    private void generateBill(ActionEvent e) {
        if (storeService.getCartItems().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Cart is empty. Cannot checkout.", "Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String billText = billGenerator.generateBillText(storeService.getCartItems());

        JTextArea billArea = new JTextArea(billText);
        billArea.setEditable(false);
        billArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        
        JScrollPane scrollPane = new JScrollPane(billArea);
        scrollPane.setPreferredSize(new Dimension(500, 450));

        try {
            billGenerator.saveBillToFile(billText);
            
            JOptionPane.showMessageDialog(this, 
                scrollPane, 
                "Receipt Saved and Generated (File: bill_*.txt)", 
                JOptionPane.INFORMATION_MESSAGE);

            storeService.clearCart();
            updateCartDisplay();

        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, 
                "Failed to save bill: " + ex.getMessage(), 
                "File I/O Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }


    public static void main(String[] args) {
        SwingUtilities.invokeLater(BillingAppGUI::new);
    }
}