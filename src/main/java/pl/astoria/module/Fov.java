package pl.astoria.module;

public class Fov extends Module {
    public Fov() {
        super("FOV", "Zmienia pole widzenia", "Render");
        nums.put("FOV", 100.0);
        ranges.put("FOV", new double[]{30, 140});
    }
}
