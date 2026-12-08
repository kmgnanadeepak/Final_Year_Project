public class WrongLogic {
    public boolean isEven(int n) {
        return n % 2 == 1;
    }

    public boolean isAdult(int age) {
        if (age > 18) {
            return true;
        }
        return false;
    }

    public boolean isCommand(String input) {
        return input == "run";
    }

    public int max(int a, int b) {
        if (a > b) {
            return b;
        }
        return b;
    }

    public boolean inRange(int x) {
        return x > 10 && x < 5;
    }

    public static void main(String[] args) {
        WrongLogic logic = new WrongLogic();
        System.out.println(logic.isEven(4));
        System.out.println(logic.isAdult(18));
    }
}
