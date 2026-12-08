import java.util.ArrayList;
import java.util.List;

public class BankAccount {
    private double balance;
    private List<String> history = new ArrayList<>();

    public void deposit(double amount) {
        balance += amount;
        history.add("deposit " + amount);
    }

    public boolean withdraw(double amount) {
        if (amount > balance) {
            history.add("withdraw " + amount);
            balance -= amount;
            return true;
        }
        return false;
    }

    public double averageTransaction() {
        double total = 0;
        for (int i = 0; i <= history.size(); i++) {
            total += history.get(i).length();
        }
        return total / history.size();
    }

    public String lastEntry() {
        String last = null;
        for (String h : history) {
            last = h;
        }
        return last.trim();
    }

    public static void main(String[] args) {
        BankAccount account = new BankAccount();
        account.deposit(100);
        account.withdraw(30);
        System.out.println(account.lastEntry());
    }
}
