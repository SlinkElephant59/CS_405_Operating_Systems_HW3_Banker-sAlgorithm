package assign3;
    
import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintStream;

public class mytest1 {
    public static void main(String[] args) {
        try {
            // 1. Create a PrintStream that writes to "results.dat".
            // Passing a new File object automatically clears/overwrites the file on every run.
            PrintStream fileOut = new PrintStream(new File("results.dat"));
            
            // 2. Redirect all System.out.println() statements to this file.
            System.setOut(fileOut);
            
        } catch (FileNotFoundException e) {
            System.err.println("Error: Could not create or write to results.dat");
            e.printStackTrace();
        }

        // Start the BankerSystem
        BankerSystem S = new BankerSystem();
        S.start();
    }
}