import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;
// сутностіgit --version
class Client implements Serializable {
    private final int id;
    private final String fullName;
    private final String address;
    private final String phoneNumber;
    public Client(int id, String fullName, String address, String phoneNumber) {
        this.id = id;
        this.fullName = fullName;
        this.address = address;
        this.phoneNumber = phoneNumber;
    }
    public String getFullName() { return fullName; }
    public String getPhoneNumber() { return phoneNumber; }
    public String toCSV() {
        return id + ";" + fullName + ";" + address + ";" + phoneNumber;
    }
}

// ієрархія
abstract class Contract implements Serializable {
    protected int id;
    protected Client client;
    protected String constructionAddress;
    protected String buildingType;
    protected double plotArea;
    protected double buildingArea;
    protected int floorsCount;
    protected LocalDate startDate;
    protected LocalDate endDate;
    protected double cost;
    public Contract(int id, Client client, String constructionAddress, String buildingType,
                    double plotArea, double buildingArea, int floorsCount,
                    LocalDate startDate, LocalDate endDate, double cost) {
        this.id = id;
        this.client = client;
        this.constructionAddress = constructionAddress;
        this.buildingType = buildingType;
        this.plotArea = plotArea;
        this.buildingArea = buildingArea;
        this.floorsCount = floorsCount;
        this.startDate = startDate;
        this.endDate = endDate;
        this.cost = cost;
    }
    public abstract String getCategory();
    public long getDurationInDays() {
        return ChronoUnit.DAYS.between(startDate, endDate);
    }
    public String getBuildingType() { return buildingType; }
    public double getBuildingArea() { return buildingArea; }
    public double getCost() { return cost; }
    public Client getClient() { return client; }
    @Override
    public String toString() {
        return String.format("ID:%d | %s (%s) | Клієнт: %s | Термін: %s - %s | Вартість: %.2f$",
                id, buildingType, getCategory(), client.getFullName(), startDate, endDate, cost);
    }
    public String toCSV() {
        return id + ";" + constructionAddress + ";" + buildingType + ";" +
                plotArea + ";" + buildingArea + ";" + floorsCount + ";" +
                startDate + ";" + endDate + ";" + cost + ";" + client.toCSV();
    }
}
class ResidentialContract extends Contract {
    public ResidentialContract(int id, Client client, String addr, String type, double pArea, double bArea, int fl, LocalDate s, LocalDate e, double c) {
        super(id, client, addr, type, pArea, bArea, fl, s, e, c);
    }
    @Override public String getCategory() { return "Житло"; }
}
class CommercialContract extends Contract {
    public CommercialContract(int id, Client client, String addr, String type, double pArea, double bArea, int fl, LocalDate s, LocalDate e, double c) {
        super(id, client, addr, type, pArea, bArea, fl, s, e, c);
    }
    @Override public String getCategory() { return "Комерція"; }
}
// створення об’єктів
class ContractFactory {
    public static boolean isCommercial(String type) {
        String t = type.toLowerCase();
        return t.contains("офіс") || t.contains("склад") || t.contains("магазин") || t.contains("цех");
    }
    public static Contract create(int id, Client client, String address, String type,
                                  double pArea, double bArea, int floors,
                                  LocalDate start, LocalDate end, double cost) {
        if (isCommercial(type)) {
            return new CommercialContract(id, client, address, type, pArea, bArea, floors, start, end, cost);
        }
        return new ResidentialContract(id, client, address, type, pArea, bArea, floors, start, end, cost);
    }
}
// ConstructionManager
class ConstructionManager {
    private List<Contract> contracts = new ArrayList<>();
    public void addContract(Contract c) { contracts.add(c); }
    public List<Contract> getAllContracts() { return contracts; }
    public void setContracts(List<Contract> contracts) { this.contracts = contracts; }
    public String getMostPopularBuildingType() {
        if (contracts.isEmpty()) return "Немає даних";
        return contracts.stream()
                .collect(Collectors.groupingBy(Contract::getBuildingType, Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> e.getKey() + " (" + e.getValue() + " замовлень)")
                .orElse("Невизначено");
    }
    public double getAverageArea() {
        return contracts.stream().mapToDouble(Contract::getBuildingArea).average().orElse(0.0);
    }
    public double getAverageDuration() {
        return contracts.stream().mapToLong(Contract::getDurationInDays).average().orElse(0.0);
    }
    public Contract getMostExpensiveContract() {
        return contracts.stream().max(Comparator.comparingDouble(Contract::getCost)).orElse(null);
    }
    public List<Client> getClientsByBuildingType(String type) {
        return contracts.stream()
                .filter(c -> c.getBuildingType().equalsIgnoreCase(type))
                .map(Contract::getClient)
                .collect(Collectors.toList());
    }
}
//Файли
class FileManager {
    private static final String FILE_NAME = "contracts_data.csv";
    public static void save(List<Contract> contracts) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(FILE_NAME))) {
            for (Contract c : contracts) {
                writer.write(c.toCSV());
                writer.newLine();
            }
        } catch (IOException e) { e.printStackTrace(); }
    }
    public static List<Contract> load() {
        List<Contract> list = new ArrayList<>();
        File file = new File(FILE_NAME);
        if (!file.exists()) return list;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split(";");
                if (p.length < 13) continue;
                Client client = new Client(Integer.parseInt(p[9]), p[10], p[11], p[12]);
                list.add(ContractFactory.create(
                        Integer.parseInt(p[0]), client, p[1], p[2],
                        Double.parseDouble(p[3]), Double.parseDouble(p[4]),
                        Integer.parseInt(p[5]), LocalDate.parse(p[6]),
                        LocalDate.parse(p[7]), Double.parseDouble(p[8])
                ));
            }
        } catch (Exception e) { System.err.println("Помилка завантаження: " + e.getMessage()); }
        return list;
    }
}
//графічний інтерфейс
class MainWindow extends JFrame {
    private final ConstructionManager manager = new ConstructionManager();
    private JTextField tfName, tfPhone, tfType, tfArea, tfCost, tfDays;
    private JTextArea display;
    public MainWindow() {
        manager.setContracts(FileManager.load());
        initUI();
    }
    private void initUI() {
        setTitle("Будівельна компанія: Робоче місце менеджера");
        setSize(1000, 700);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));
        add(createLeftPanel(), BorderLayout.WEST);
        add(createCenterPanel(), BorderLayout.CENTER);
        refreshList(); // Початкове відображення списку
    }
    private JPanel createLeftPanel() {
        JPanel container = new JPanel(new BorderLayout());
        container.setPreferredSize(new Dimension(300, 0));
        container.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        // Форма вводу
        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
        form.setBorder(BorderFactory.createTitledBorder("Новий контракт"));
        tfName = new JTextField(); tfPhone = new JTextField();
        tfType = new JTextField("Квартира"); tfArea = new JTextField("0.0");
        tfCost = new JTextField("0.0"); tfDays = new JTextField("30");
        form.add(new JLabel("ПІБ Клієнта:")); form.add(tfName);
        form.add(new JLabel("Телефон:")); form.add(tfPhone);
        form.add(new JLabel("Тип будівлі:")); form.add(tfType);
        form.add(new JLabel("Площа (м²):")); form.add(tfArea);
        form.add(new JLabel("Вартість ($):")); form.add(tfCost);
        form.add(new JLabel("Термін (днів):")); form.add(tfDays);
        JButton btnAdd = new JButton("Укласти контракт");
        btnAdd.setBackground(new Color(144, 238, 144));
        btnAdd.addActionListener(e -> handleAdd());
        form.add(btnAdd);
        // Кнопки дій
        JPanel actions = new JPanel(new GridLayout(0, 1, 5, 5));
        actions.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        addButton(actions, "Список контрактів", e -> refreshList());
        addButton(actions, "Звіт (Статистика)", e -> showStats());
        addButton(actions, "Пошук клієнтів", e -> findClients());
        addButton(actions, "Зберегти базу", e -> {
            FileManager.save(manager.getAllContracts());
            JOptionPane.showMessageDialog(this, "Базу збережено!");
        });
        container.add(form, BorderLayout.NORTH);
        container.add(actions, BorderLayout.CENTER);
        return container;
    }
    private void addButton(JPanel p, String title, java.awt.event.ActionListener al) {
        JButton b = new JButton(title);
        b.addActionListener(al);
        p.add(b);
    }
    private JScrollPane createCenterPanel() {
        display = new JTextArea();
        display.setEditable(false);
        display.setFont(new Font("Monospaced", Font.PLAIN, 12));
        display.setMargin(new Insets(10, 10, 10, 10));
        JScrollPane sp = new JScrollPane(display);
        sp.setBorder(BorderFactory.createTitledBorder("Інформаційна панель"));
        return sp;
    }
    private void handleAdd() {
        try {
            int id = manager.getAllContracts().size() + 1;
            Client client = new Client(id, tfName.getText(), "Адреса не вказана", tfPhone.getText());
            Contract contract = ContractFactory.create(
                    id, client, "Будмайданчик #" + id, tfType.getText(),
                    0.0, Double.parseDouble(tfArea.getText()), 1,
                    LocalDate.now(), LocalDate.now().plusDays(Integer.parseInt(tfDays.getText())),
                    Double.parseDouble(tfCost.getText())
            );
            manager.addContract(contract);
            display.append("\n>>> Успішно додано: " + contract.getCategory() + " (ID:" + id + ")");
            clearInputs();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Помилка введення! Перевірте числа.");
        }
    }
    private void refreshList() {
        display.setText("=== СПИСОК УСІХ КОНТРАКТІВ ===\n");
        manager.getAllContracts().forEach(c -> display.append(c + "\n"));
    }
    private void showStats() {
        display.setText("=== АНАЛІТИЧНИЙ ЗВІТ ===\n");
        display.append("1. Найпопулярніша будівля: " + manager.getMostPopularBuildingType() + "\n");
        display.append(String.format("2. Середня площа: %.2f м²\n", manager.getAverageArea()));
        display.append(String.format("3. Середній термін: %.1f днів\n", manager.getAverageDuration()));
        Contract expensive = manager.getMostExpensiveContract();
        if (expensive != null) {
            display.append("4. Найдорожчий контракт: " + expensive.getCost() + " (" + expensive.getBuildingType() + ")\n");
        }
    }
    private void findClients() {
        String type = JOptionPane.showInputDialog(this, "Введіть тип будівлі:");
        if (type != null && !type.isEmpty()) {
            List<Client> clients = manager.getClientsByBuildingType(type);
            display.setText("=== ПОШУК КЛІЄНТІВ (" + type.toUpperCase() + ") ===\n");
            if (clients.isEmpty()) display.append("Нікого не знайдено.\n");
            clients.forEach(c -> display.append("• " + c.getFullName() + " (Тел: " + c.getPhoneNumber() + ")\n"));
        }
    }
    private void clearInputs() {
        tfName.setText("");
        tfPhone.setText("");
        tfCost.setText("0.0");
    }
}
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainWindow().setVisible(true));
    }
}
