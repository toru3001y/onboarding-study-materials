package com.example.permit.verify;

/** 例外の連鎖を、ログに貼れる形で出力する。 */
final class Chain {

    private Chain() {
    }

    static void print(String label, Throwable ex) {
        System.out.println("===== " + label + " =====");
        System.out.println(ex);
        for (Throwable c = ex.getCause(); c != null; c = c.getCause()) {
            System.out.println("Caused by: " + c);
        }
        System.out.println("===== end " + label + " =====");
    }
}
