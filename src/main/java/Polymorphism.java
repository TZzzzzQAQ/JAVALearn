public class Polymorphism {
    public static void main(String[] args) {
        B b = new B();
        A a = b;

        System.out.println("=== Field access (hiding) ===");
        System.out.println("b.count = " + b.count);
        System.out.println("a.count = " + a.count);
        System.out.println("((A)b).count = " + ((A) b).count);
        System.out.println("a == b -> " + (a == b));

        System.out.println("=== Method dispatch (overriding) ===");
        b.function();
        a.function();

        System.out.println("=== sum() trace ===");
        System.out.println("b.sum() = " + b.sum());
        System.out.println("a.sum() = " + a.sum());
    }
}

class A {
    int count = 10;

    public void function() {
        System.out.println("A.function -> this.count(A) = " + this.count);
    }

    public int sum() {
        int fromField = this.count;
        int fromMethod = getCount();
        System.out.println("A.sum -> this.count(A) = " + fromField + ", getCount()(dynamic) = " + fromMethod);
        return fromField + fromMethod;
    }

    public int getCount() {
        return this.count;
    }
}

class B extends A {
    int count = 20;

    @Override
    public void function() {
        System.out.println("B.function -> this.count(B) = " + this.count + ", super.count(A) = " + super.count);
    }

    @Override
    public int getCount() {
        return this.count;
    }
}
