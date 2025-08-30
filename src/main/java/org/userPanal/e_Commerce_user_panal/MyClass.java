package org.userPanal.e_Commerce_user_panal;

public class MyClass {
    public static void main(String[] arg) {
        int x = 321;
        int result = 0;
        while (x != 0) {
            int lastDigit = x % 10;
           result = (result * 10 ) + lastDigit ;
           x = x /10;
        }
        System.out.println(result);
    }
}
