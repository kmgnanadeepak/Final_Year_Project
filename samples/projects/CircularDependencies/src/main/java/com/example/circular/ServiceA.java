package com.example.circular;

public class ServiceA {
    private ServiceB serviceB;

    public ServiceA(ServiceB serviceB) {
        this.serviceB = serviceB;
    }

    public String processA(String input) {
        if (input == null) {
            return null;
        }
        return serviceB.processB(input.toUpperCase());
    }

    public void setServiceB(ServiceB serviceB) {
        this.serviceB = serviceB;
    }
}
