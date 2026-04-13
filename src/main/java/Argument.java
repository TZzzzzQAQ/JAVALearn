public class Argument {
    public static void main(String[] args) {
        Person person = new Person("Jack", 18);
        person.function(person);
        System.out.println(person.name);
    }
}

class Person {
    public String name;
    public int age;

    public Person(String name, int age) {
        this.name = name;
        this.age = age;
    }

    public void function(Person p) {
        p = null;
    }
}
