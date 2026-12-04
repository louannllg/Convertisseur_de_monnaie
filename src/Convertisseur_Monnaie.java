import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.util.List;
import org.json.JSONObject;


public class Convertisseur_Monnaie {

    int frameWidth = 900; 
    int frameHeight = 500;

    Color mainBackgroundColor = new Color(248, 248, 255);
    Color successColor = new Color(50, 150, 50);
    Color buttonColor = new Color(60, 140, 255);

    final Font largeFont = new Font("SansSerif", Font.BOLD, 18);
    final Font resultFont = new Font("SansSerif", Font.BOLD, 26);
    final Font historyFont = new Font("Monospaced", Font.PLAIN, 12); 

    private static final String API_URL = "https://open.er-api.com/v6/latest/EUR";
    private static final List<String> TOP_CURRENCIES = Arrays.asList(
        "EUR", "USD", "JPY", "GBP", "AUD", "CAD", "CHF", "CNY", "SEK", "NZD", // J'ai intentionnellement mis les 20 unités de devises les plus importantes
        "MXN", "SGD", "HKD", "NOK", "KRW", "TRY", "RUB", "INR", "BRL", "ZAR"
    );


    JFrame frame = new JFrame("Convertisseur de Devises Professionnel");
    JPanel centerPanel = new JPanel();
    JPanel resultPanel = new JPanel();
    JPanel historyPanel = new JPanel(); 
    JTextArea historyArea = new JTextArea(); 
    JComboBox<String> fromCurrency, toCurrency;
    JTextField amountField;
    JLabel resultLabel = new JLabel("Résultat: 0.00");


    private Map<String, Double> rates = new HashMap<>();
    Convertisseur_Monnaie() {

        frame.setSize(frameWidth, frameHeight);
        frame.setPreferredSize(new Dimension(frameWidth, frameHeight));
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());

        List<String> availableCurrencies = initializeRates();
        String[] currencies = availableCurrencies.toArray(new String[0]);
        setupCenterPanel(currencies);
        setupResultPanel();
        setupHistoryPanel(); 

        frame.add(centerPanel, BorderLayout.CENTER);
        frame.add(resultPanel, BorderLayout.SOUTH);
        frame.add(historyPanel, BorderLayout.EAST); 
        frame.pack();
        frame.setVisible(true);
    }

    private List<String> initializeRates() {
        List<String> availableCurrencies = new ArrayList<>();
        try {
            rates = fetchRatesFromApi();

            for (String code : TOP_CURRENCIES) {
                if (rates.containsKey(code)) {
                    availableCurrencies.add(code);
                }
            }
            Collections.sort(availableCurrencies);
            if (availableCurrencies.contains("EUR")) {
                availableCurrencies.remove("EUR");
                availableCurrencies.add(0, "EUR");
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(frame, "Erreur API : Impossible de récupérer les taux. Utilisation des valeurs par défaut.", "Erreur Taux", JOptionPane.ERROR_MESSAGE);
            availableCurrencies = Arrays.asList("EUR", "USD", "GBP");
            rates.put("EUR", 1.0);
            rates.put("USD", 1.08);
            rates.put("GBP", 0.86);
        }
        return availableCurrencies;
    }

    private void setupCenterPanel(String[] currencies) {
        centerPanel.setLayout(new GridBagLayout());
        centerPanel.setBorder(new EmptyBorder(30, 30, 30, 30));
        centerPanel.setBackground(mainBackgroundColor);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 5, 10, 5);
        amountField = new JTextField("100.0");
        amountField.setFont(largeFont);

        fromCurrency = new JComboBox<>(currencies);
        fromCurrency.setFont(largeFont);

        toCurrency = new JComboBox<>(currencies);
        toCurrency.setFont(largeFont);

        JButton convertButton = new JButton("Convertir (Calculer)");
        convertButton.setFont(resultFont);
        convertButton.setBackground(buttonColor);
        convertButton.setForeground(Color.WHITE);
        convertButton.setFocusable(false);

        JLabel amountLabel = new JLabel("MONTANT :");
        amountLabel.setFont(largeFont);
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.3;
        centerPanel.add(amountLabel, gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 0.7;
        centerPanel.add(amountField, gbc);

        JLabel fromLabel = new JLabel("DE :");
        fromLabel.setFont(largeFont);
        gbc.gridx = 0; gbc.gridy = 1;
        centerPanel.add(fromLabel, gbc);
        gbc.gridx = 1; gbc.gridy = 1;
        centerPanel.add(fromCurrency, gbc);

        JLabel toLabel = new JLabel("VERS :");
        toLabel.setFont(largeFont);
        gbc.gridx = 0; gbc.gridy = 2;
        centerPanel.add(toLabel, gbc);
        gbc.gridx = 1; gbc.gridy = 2;
        centerPanel.add(toCurrency, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        gbc.ipady = 15;
        centerPanel.add(convertButton, gbc);

        if (Arrays.asList(currencies).contains("USD")) {
            toCurrency.setSelectedItem("USD");
        }
        convertButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e){
                performConversion();
            }
        });
    }

    private void setupResultPanel() {
        resultLabel.setFont(resultFont);
        resultLabel.setHorizontalAlignment(SwingConstants.CENTER);
        resultLabel.setForeground(successColor);

        resultPanel.setLayout(new BorderLayout());
        resultPanel.setBorder(BorderFactory.createCompoundBorder(
            new EmptyBorder(20, 20, 20, 20),
            new LineBorder(new Color(150, 150, 150), 1, true)
        ));
        resultPanel.setBackground(Color.WHITE);
        resultPanel.add(resultLabel, BorderLayout.CENTER);
    }

    private void setupHistoryPanel() {
        historyPanel.setLayout(new BorderLayout());
        historyPanel.setPreferredSize(new Dimension(320, frameHeight));
        historyPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        historyPanel.setBackground(new Color(60, 140, 255));

        JLabel titleLabel = new JLabel("HISTORIQUE DES CONVERSIONS");
        titleLabel.setFont(largeFont);
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        titleLabel.setBorder(new EmptyBorder(0, 0, 10, 0));
        titleLabel.setForeground(Color.WHITE);

        historyArea.setFont(historyFont);
        historyArea.setEditable(false); 

        JScrollPane scrollPane = new JScrollPane(historyArea); 
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setBorder(new LineBorder(Color.GRAY, 1));

        historyPanel.add(titleLabel, BorderLayout.NORTH);
        historyPanel.add(scrollPane, BorderLayout.CENTER);
    }


    private Map<String, Double> fetchRatesFromApi() throws Exception {
        URL url = new URL(API_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");

        if (conn.getResponseCode() != 200) {
              throw new RuntimeException("Erreur HTTP: " + conn.getResponseCode());
        }

        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        String content = br.lines().reduce("", (accumulator, line) -> accumulator + line);

        br.close();
        conn.disconnect();

        JSONObject json = new JSONObject(content);
        JSONObject ratesJson = json.getJSONObject("rates");

        Map<String, Double> ratesMap = new HashMap<>();

        for (Object keyObj : ratesJson.keySet()) {
            String key = (String) keyObj;
            ratesMap.put(key, ratesJson.getDouble(key));
        }
        return ratesMap;
    }

    private void performConversion() {
        try {
            double amount = Double.parseDouble(amountField.getText());
            String from = (String) fromCurrency.getSelectedItem();
            String to = (String) toCurrency.getSelectedItem();
            double rateFrom = rates.get(from);
            double rateTo = rates.get(to);

            double finalRate = rateTo / rateFrom;
            double result = amount * finalRate;

            String resultText = String.format("%s %s", removeZeroDecimal(result), to);
            resultLabel.setText(String.format("Résultat: %s", resultText));
            resultLabel.setForeground(successColor);

            String historyEntry = String.format("-> %.2f %s = %s %s%n", amount, from, resultText, to);
            historyArea.append(historyEntry);


        } catch (NumberFormatException ex) {
            resultLabel.setText("Montant Invalide !");
            resultLabel.setForeground(Color.RED);
            JOptionPane.showMessageDialog(frame, "Veuillez entrer un montant numérique valide.", "Erreur", JOptionPane.ERROR_MESSAGE);
        } catch (NullPointerException ex) {
            resultLabel.setText("Erreur de Taux!");
            resultLabel.setForeground(Color.RED);
            JOptionPane.showMessageDialog(frame, "Erreur: Taux manquant pour la devise sélectionnée.", "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    String removeZeroDecimal(double num) {
        if (num == (long) num) {
            return String.format("%d", (long) num);
        } else {
            return String.format("%.2f", num);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Convertisseur_Monnaie());
    }
}