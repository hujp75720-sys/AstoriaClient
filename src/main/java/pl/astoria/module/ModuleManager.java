package pl.astoria.module;

import pl.astoria.gui.AutoRynek;

import java.util.*;

public class ModuleManager {
    public final List<Module> all = new ArrayList<>();
    public final Tracers tracers = add(new Tracers());
    public final Hitboxes hitboxes = add(new Hitboxes());
    public final KillAura aura = add(new KillAura());
    public final AutoHouse autoHouse = add(new AutoHouse());
    public final AutoDrip autoDrip = add(new AutoDrip());
    public final Freecam freecam = add(new Freecam());
    public final ElytraTarget elytraTarget = add(new ElytraTarget());
    public final Fov fov = add(new Fov());
    public final XRay xray = add(new XRay());
    public final NameTags nameTags = add(new NameTags());
    public final TridentBoost tridentBoost = add(new TridentBoost());
    public final BaseFinder baseFinder = add(new BaseFinder());
    public final AutoRynek autoRynek = add(new AutoRynek());

    private <T extends Module> T add(T m) { all.add(m); return m; }
}