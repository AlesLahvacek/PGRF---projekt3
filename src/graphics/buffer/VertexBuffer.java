package graphics.buffer;

import transforms.Point3D;

public class VertexBuffer {

    private final Point3D[] vertices;

    public VertexBuffer(Point3D... vertices) {
        // TODO (cvičení 9): Vytvořte interní pole vrcholů a pomocí clone() do něj uložte kopii vstupního pole.
        this.vertices = vertices.clone();
    }

    public int size() {
        // TODO (cvičení 9): Vraťte počet vrcholů uložených v interním poli.
        return vertices.length;
    }

    public Point3D get(int index) {
        // TODO (cvičení 9): Vraťte vrchol na zadaném indexu. Neplatný index automaticky vyvolá výjimku.
        return vertices[index];
    }

}
