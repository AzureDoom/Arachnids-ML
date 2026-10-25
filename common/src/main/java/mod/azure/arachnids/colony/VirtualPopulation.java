package mod.azure.arachnids.colony;

import net.minecraft.nbt.CompoundTag;

public final class VirtualPopulation {

    private int virtualChariots = 0;

    private int virtualWorkers = 0;

    private int virtualWarriors = 0;

    private int virtualHoppers = 0;

    private int virtualTankers = 0;

    private int virtualPlasmas = 0;

    private int virtualScorpions = 0;

    public int getVirtualTankers() {
        return virtualTankers;
    }

    public int getVirtualPlasmas() {
        return virtualPlasmas;
    }

    public int getVirtualScorpions() {
        return virtualScorpions;
    }

    public void killVirtualTanker() {
        virtualTankers = Math.max(0, virtualTankers - 1);
    }

    public void killVirtualPlasma() {
        virtualPlasmas = Math.max(0, virtualPlasmas - 1);
    }

    public void killVirtualScorpion() {
        virtualScorpions = Math.max(0, virtualScorpions - 1);
    }

    public void regenTanker(int count) {
        virtualTankers += count;
    }

    public void regenPlasma(int count) {
        virtualPlasmas += count;
    }

    public void regenScorpion(int count) {
        virtualScorpions += count;
    }

    public boolean takeVirtualTanker() {
        if (virtualTankers <= 0)
            return false;
        virtualTankers--;
        return true;
    }

    public boolean takeVirtualPlasma() {
        if (virtualPlasmas <= 0)
            return false;
        virtualPlasmas--;
        return true;
    }

    public boolean takeVirtualScorpion() {
        if (virtualScorpions <= 0)
            return false;
        virtualScorpions--;
        return true;
    }

    public int getVirtualChariots() {
        return virtualChariots;
    }

    public int getVirtualWorkers() {
        return virtualWorkers;
    }

    public int getVirtualWarriors() {
        return virtualWarriors;
    }

    public int getVirtualHoppers() {
        return virtualHoppers;
    }

    public void setVirtualChariots(int n) {
        virtualChariots = Math.max(0, n);
    }

    public void setVirtualWorkers(int n) {
        virtualWorkers = Math.max(0, n);
    }

    public void setVirtualWarriors(int n) {
        virtualWarriors = Math.max(0, n);
    }

    public void setVirtualHoppers(int n) {
        virtualHoppers = Math.max(0, n);
    }

    public void killVirtualChariots() {
        virtualChariots = Math.max(0, virtualChariots - 1);
    }

    public void killVirtualWorker() {
        virtualWorkers = Math.max(0, virtualWorkers - 1);
    }

    public void killVirtualWarrior() {
        virtualWarriors = Math.max(0, virtualWarriors - 1);
    }

    public void killVirtualHopper() {
        virtualHoppers = Math.max(0, virtualHoppers - 1);
    }

    public void regenChariot(int count) {
        virtualChariots += count;
    }

    public void regenWorker(int count) {
        virtualWorkers += count;
    }

    public void regenWarrior(int count) {
        virtualWarriors += count;
    }

    public void regenHopper(int count) {
        virtualHoppers += count;
    }

    public int total() {
        return virtualWorkers + virtualWarriors + virtualHoppers + virtualTankers + virtualPlasmas + virtualScorpions;
    }

    public CompoundTag save() {
        var tag = new CompoundTag();

        tag.putInt("Workers", virtualWorkers);
        tag.putInt("Warriors", virtualWarriors);
        tag.putInt("Hoppers", virtualHoppers);
        tag.putInt("Chariots", virtualChariots);
        tag.putInt("Tankers", virtualTankers);
        tag.putInt("Plasmas", virtualPlasmas);
        tag.putInt("Scorpions", virtualScorpions);

        return tag;
    }

    public void load(CompoundTag tag) {
        setVirtualWorkers(tag.getInt("Workers"));
        setVirtualWarriors(tag.getInt("Warriors"));
        setVirtualHoppers(tag.getInt("Hoppers"));
        setVirtualChariots(tag.getInt("Chariots"));
        virtualTankers = Math.max(0, tag.getInt("Tankers"));
        virtualPlasmas = Math.max(0, tag.getInt("Plasmas"));
        virtualScorpions = Math.max(0, tag.getInt("Scorpions"));
    }

    @Override
    public String toString() {
        return String.format(
            "VirtualPop{w=%d, wa=%d, h=%d, c=%d, t=%d, p=%d, s=%d}",
            virtualWorkers,
            virtualWarriors,
            virtualHoppers,
            virtualChariots,
            virtualTankers,
            virtualPlasmas,
            virtualScorpions
        );
    }
}
