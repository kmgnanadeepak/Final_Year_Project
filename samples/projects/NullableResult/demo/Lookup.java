package demo;

class Lookup {
    String find(boolean available) {
        if (available) return "ready";
        return null;
    }
}
