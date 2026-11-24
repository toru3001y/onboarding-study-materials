package com.example.permit.notice;

/** 例外の連鎖を、ログに出る形（toString と Caused by:）で標準出力に書く。 */
final class Chain {

    private Chain() {
    }

    static void print(String label, Throwable t) {
        System.out.println("===== " + label + " =====");
        System.out.println(t);
        for (Throwable c = t.getCause(); c != null; c = c.getCause()) {
            System.out.println("Caused by: " + c);
        }
        System.out.println("===== end " + label + " =====");
    }
}
