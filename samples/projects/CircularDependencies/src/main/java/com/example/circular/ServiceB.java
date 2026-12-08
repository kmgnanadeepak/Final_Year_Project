package com.example.circular;

public class ServiceB {
    private ServiceA serviceA;

    public ServiceB(ServiceA serviceA) {
        this.serviceA = serviceA;
    }

    public String processB(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return serviceA.processA(input.toLowerCase());
    }

    public void setServiceA(ServiceA serviceA) {
        this.serviceA = serviceA;
    }
}
