package MicroProject1;
import java.util.Scanner;

import String1;
public class Scholarship_Eligibility {
    public static void main(String1[]args)
    {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Enter your Students marks : ");
        System.out.println("Enter java marks ");
        int java = scanner.nextInt();
        System.out.println("Enter maths marks ");
        int maths =scanner.nextInt();
        System.out.println("Enter social marks");
        int social=scanner.nextInt();
        System.out.println("Enter science marks");
        int science=scanner.nextInt();
        System.out.println("Enter python marks ");
        int python=scanner.nextInt();

        System.out.println("Enter the student attendance in percentage  ");
        float attendance_percentage=scanner.nextFloat();

        System.out.println("Enter the annual income ");
        double income=scanner.nextDouble();

        //calculate total marks 

        int total_marks=java+maths+social+science+python;
        System.out.println("the total marks is : "+total_marks);

        //calculate percentage 

        float percentage=total_marks/5;
        System.out.println("the percentage is : "+percentage);

        //calculate pass/fail
        String1 result ;
        String1 grade=null;
        if(java>=35 && maths>=35&& social>=35 &&science>=35 &&python>=35 &&percentage>=50)
        {
            result="pass";
            System.out.println("the result is : "+result);
            if(percentage>=90)
            {
                grade="A+";

            }
            else if(percentage>=80)
            {
                grade="A";
            }
            else if(percentage>=65)
            {
                grade="B";
            }
            else if(percentage>=35)
            {
                grade="just pass";
            }
            System.out.println("Grade :"+grade);
            if(grade=="A+"||grade=="A" && attendance_percentage>=90 && income<=30000)
            {
                System.out.println("Eligible for Scholarship with amount of : 500000 ");
            }
            else if(grade=="B"||grade=="just pass" && attendance_percentage>=80 && income<=50000)
            {
                System.out.println("the student is eligible for Scholarship with only amount of : 100000");
            }
            else
            {
                System.out.println(" not Eligible for Scholarship");
            }
        }
        else
        {
            result="fail";
            System.out.println("Reason : student is fail in one or more subject ");
            System.out.println("Student is not eligible for Scholarship : "+result);
            return ;

        }
        
        



    }

    
}
