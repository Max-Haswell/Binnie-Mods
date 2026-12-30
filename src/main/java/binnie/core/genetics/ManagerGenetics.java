package binnie.core.genetics;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import binnie.Binnie;
import binnie.botany.api.IFlowerRoot;
import binnie.botany.genetics.AlleleColor;
import binnie.core.BinnieCore;
import binnie.core.ManagerBase;
import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

import forestry.api.apiculture.IBeeRoot;
import forestry.api.arboriculture.ITreeRoot;
import forestry.api.genetics.AlleleManager;
import forestry.api.genetics.EnumTolerance;
import forestry.api.genetics.IAllele;
import forestry.api.genetics.IAlleleFloat;
import forestry.api.genetics.IAlleleInteger;
import forestry.api.genetics.IAlleleSpecies;
import forestry.api.genetics.IChromosomeType;
import forestry.api.genetics.IGenome;
import forestry.api.genetics.IIndividual;
import forestry.api.genetics.ISpeciesRoot;
import forestry.api.lepidopterology.IButterflyRoot;

public class ManagerGenetics extends ManagerBase {

    public BreedingSystem beeBreedingSystem;
    public BreedingSystem treeBreedingSystem;
    public BreedingSystem mothBreedingSystem;
    public BreedingSystem flowerBreedingSystem;
    private final Map<ISpeciesRoot, BreedingSystem> breedingSystems;
    private final List<IChromosomeType> invalidChromosomeTypes;
    private final Map<ISpeciesRoot, Map<IChromosomeType, List<IAllele>>> chromosomeArray;
    private String lastRefreshFingerprint;

    public ManagerGenetics() {
        breedingSystems = new LinkedHashMap<>();
        invalidChromosomeTypes = new ArrayList<>();
        chromosomeArray = new LinkedHashMap<>();
    }

    @Override
    public void init() {
        if (BinnieCore.isApicultureActive()) {
            beeBreedingSystem = new BeeBreedingSystem();
        }
        if (BinnieCore.isArboricultureActive()) {
            treeBreedingSystem = new TreeBreedingSystem();
        }
        if (BinnieCore.isLepidopteryActive()) {
            mothBreedingSystem = new MothBreedingSystem();
        }

        flowerBreedingSystem = new FlowerBreedingSystem();
    }

    @Override
    public void postInit() {
        refreshData(true);
    }

    @Override
    public void registerEventHandler() {
        MinecraftForge.EVENT_BUS.register(new EventHandler());
    }

    public ITreeRoot getTreeRoot() {
        return (ITreeRoot) AlleleManager.alleleRegistry.getSpeciesRoot("rootTrees");
    }

    public IBeeRoot getBeeRoot() {
        return (IBeeRoot) AlleleManager.alleleRegistry.getSpeciesRoot("rootBees");
    }

    public IButterflyRoot getButterflyRoot() {
        return (IButterflyRoot) AlleleManager.alleleRegistry.getSpeciesRoot("rootButterflies");
    }

    public IFlowerRoot getFlowerRoot() {
        return (IFlowerRoot) AlleleManager.alleleRegistry.getSpeciesRoot("rootFlowers");
    }

    public BreedingSystem getSystem(String string) {
        if (string == null) {
            return null;
        }
        for (BreedingSystem system : breedingSystems.values()) {
            String ident;
            try {
                ident = system.getIdent();
            } catch (RuntimeException ex) {
                // A system whose species root is not (yet) registered cannot match by UID.
                continue;
            }
            if (string.equals(ident)) {
                return system;
            }
        }
        return null;
    }

    public BreedingSystem getSystem(ISpeciesRoot root) {
        // Fix NPE
        if (root == null) {
            return null;
        }
        return getSystem(root.getUID());
    }

    public ISpeciesRoot getSpeciesRoot(IAlleleSpecies species) {
        if (species == null) {
            return null;
        }
        for (ISpeciesRoot root : AlleleManager.alleleRegistry.getSpeciesRoot().values()) {
            IChromosomeType[] karyotype = root.getKaryotype();
            if (karyotype.length > 0 && karyotype[0].getAlleleClass().isInstance(species)) {
                return root;
            }
        }
        return null;
    }

    public int[] getTolerance(EnumTolerance tol) {
        return Tolerance.values()[tol.ordinal()].getBounds();
    }

    public Collection<BreedingSystem> getActiveSystems() {
        return breedingSystems.values();
    }

    public void registerBreedingSystem(BreedingSystem system) {
        if (system == null || system.getSpeciesRoot() == null) {
            return;
        }
        breedingSystems.put(system.getSpeciesRoot(), system);
    }

    public BreedingSystem getConversionSystem(ItemStack stack) {
        for (BreedingSystem system : getActiveSystems()) {
            if (system.getConversion(stack) != null) {
                return system;
            }
        }
        return null;
    }

    public ItemStack getConversionStack(ItemStack stack) {
        BreedingSystem system = getConversionSystem(stack);
        return (system == null) ? null : system.getConversionStack(stack);
    }

    public IIndividual getConversion(ItemStack stack) {
        BreedingSystem system = getConversionSystem(stack);
        return (system == null) ? null : system.getConversion(stack);
    }

    private void refreshData(boolean force) {
        String fingerprint = computeRefreshFingerprint();
        if (!force && fingerprint.equals(lastRefreshFingerprint)) {
            // Nothing in the allele registries changed (typical case: loading another dimension).
            // Rebuilding every chromosome map and breeding array on each world load is wasteful.
            return;
        }
        loadAlleles();
        for (BreedingSystem system : Binnie.Genetics.getActiveSystems()) {
            system.calculateArrays();
        }
        lastRefreshFingerprint = fingerprint;
    }

    private String computeRefreshFingerprint() {
        StringBuilder fingerprint = new StringBuilder();
        fingerprint.append(breedingSystems.size()).append(';');
        for (ISpeciesRoot root : AlleleManager.alleleRegistry.getSpeciesRoot().values()) {
            fingerprint.append(root.getUID()).append(':');
            fingerprint.append(root.getKaryotype().length).append(':');
            Iterable<? extends IIndividual> templates = root.getIndividualTemplates();
            int templateCount = 0;
            if (templates != null) {
                for (IIndividual template : templates) {
                    fingerprint.append(System.identityHashCode(template)).append(',');
                    templateCount++;
                }
            }
            fingerprint.append(templateCount).append(':');
            fingerprint.append(';');
        }
        return fingerprint.toString();
    }

    private void loadAlleles() {
        invalidChromosomeTypes.clear();
        chromosomeArray.clear();
        for (ISpeciesRoot root : AlleleManager.alleleRegistry.getSpeciesRoot().values()) {
            BreedingSystem system = getSystem(root);
            if (system == null) {
                // Roots without a Binnie breeding system exist when a Forestry module is disabled or
                // another mod registered its own root. Skip them instead of failing the whole refresh.
                FMLLog.warning(
                        "[Binnie] No breeding system registered for species root %s; skipping its alleles.",
                        root.getUID());
                continue;
            }
            Map<IChromosomeType, List<IAllele>> chromosomeMap = new LinkedHashMap<>();
            for (IChromosomeType chromosome : root.getKaryotype()) {
                TreeSet<IAllele> alleles = new TreeSet<>(new ComparatorAllele());
                for (IIndividual individual : root.getIndividualTemplates()) {
                    IGenome genome = individual.getGenome();
                    try {
                        IAllele a1 = genome.getActiveAllele(chromosome);
                        IAllele a2 = genome.getInactiveAllele(chromosome);
                        if (chromosome.getAlleleClass().isInstance(a1)) {
                            alleles.add(a1);
                        }
                        if (!chromosome.getAlleleClass().isInstance(a2)) {
                            continue;
                        }
                        alleles.add(a2);
                    } catch (Exception ex) {
                        // ignored
                    }
                }

                system.addExtraAlleles(chromosome, alleles);
                if (alleles.isEmpty()) {
                    invalidChromosomeTypes.add(chromosome);
                } else {
                    List<IAllele> alleleList = new ArrayList<>(alleles);
                    chromosomeMap.put(chromosome, alleleList);
                }
            }
            chromosomeArray.put(root, chromosomeMap);
        }
    }

    public Map<IChromosomeType, List<IAllele>> getChromosomeMap(ISpeciesRoot root) {
        Map<IChromosomeType, List<IAllele>> chromosomeMap = chromosomeArray.get(root);
        return chromosomeMap != null ? chromosomeMap : Collections.emptyMap();
    }

    public Collection<IChromosomeType> getActiveChromosomes(ISpeciesRoot root) {
        return getChromosomeMap(root).keySet();
    }

    public boolean isInvalidChromosome(IChromosomeType type) {
        return invalidChromosomeTypes.contains(type);
    }

    static class ComparatorAllele implements Comparator<IAllele> {

        @Override
        public int compare(IAllele o1, IAllele o2) {
            if (o1 == o2) {
                return 0;
            }
            if (o1 == null) {
                return -1;
            }
            if (o2 == null) {
                return 1;
            }
            if (o1 instanceof IAlleleFloat af1 && o2 instanceof IAlleleFloat af2) {
                return Float.compare(af1.getValue(), af2.getValue());
            }
            if (o1 instanceof IAlleleInteger ai1 && o2 instanceof IAlleleInteger ai2 && !(o1 instanceof AlleleColor)) {
                return Integer.compare(ai1.getValue(), ai2.getValue());
            }
            String uid1 = o1.getUID();
            String uid2 = o2.getUID();
            if (uid1 == null) {
                return uid2 == null ? 0 : -1;
            }
            if (uid2 == null) {
                return 1;
            }
            return uid1.compareTo(uid2);
        }
    }

    public class EventHandler {

        @SubscribeEvent
        public void onWorldLoad(WorldEvent.Load event) {
            refreshData(false);
        }
    }
}
