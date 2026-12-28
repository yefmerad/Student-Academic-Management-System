
package sams;

import java.util.Scanner;

import sams.model.Administrator;
import sams.service.AuthenticationService;

public class AdminAccountSetup {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        AuthenticationService authenticationService =
                new AuthenticationService();

        System.out.println("================================");
        System.out.println("     SAMS ADMIN ACCOUNT SETUP");
        System.out.println("================================");

        System.out.print("Enter Admin ID: ");
        String userId = scanner.nextLine().trim();

        System.out.print("Enter Username: ");
        String userName = scanner.nextLine().trim();

        System.out.print("Enter Password: ");
        String password = scanner.nextLine();

        System.out.print("Enter Full Name: ");
        String fullName = scanner.nextLine().trim();

        System.out.print("Enter Email: ");
        String email = scanner.nextLine().trim();

        System.out.print("Enter Phone Number: ");
        String phoneNumber = scanner.nextLine().trim();

        try {

            Administrator administrator = new Administrator(
                    userId,
                    userName,
                    password,
                    fullName,
                    email,
                    phoneNumber
            );

            authenticationService.registerUser(administrator);

            System.out.println();
            System.out.println("Administrator account created successfully!");

        } catch (IllegalArgumentException e) {

            System.out.println();
            System.out.println("Account creation failed: " + e.getMessage());

        }

        scanner.close();
    }
}
