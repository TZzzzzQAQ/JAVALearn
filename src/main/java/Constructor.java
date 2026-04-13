public class Constructor {
    public static void main(String[] args) {
        Dog buddy = new Dog("Buddy", 3);
        Cat whiskers = new Cat("Whiskers", 2);
        Animal max = new Dog("Max", 5);
        Animal kitty = new Cat("Kitty", 1);

        Dog dog = new Dog();
        Cat cat = new Cat();
        Animal animal = new Dog();
        Animal animal1 = new Cat();
    }
}

class Animal {
    public String name;
    public int age;

    public Animal() {
        System.out.println("Default constructor");
    }

    public Animal(String name, int age) {
        System.out.println("Animal constructor");
        this.name = name;
        this.age = age;
    }
}

class Dog extends Animal {
    public Dog() {
        System.out.println("Dog default constructor");
    }

    public Dog(String name, int age) {
        super(name, age);
        System.out.println("Dog constructor");
    }
}

class Cat extends Animal {
    public Cat() {
        System.out.println("Cat default constructor");
    }

    public Cat(String name, int age) {
        super(name, age);
        System.out.println("Cat constructor");
    }
}