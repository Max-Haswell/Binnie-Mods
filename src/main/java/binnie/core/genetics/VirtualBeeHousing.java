package binnie.core.genetics;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraft.world.biome.BiomeGenBase;

import com.google.common.collect.ImmutableSet;
import com.mojang.authlib.GameProfile;

import forestry.api.apiculture.IBee;
import forestry.api.apiculture.IBeeGenome;
import forestry.api.apiculture.IBeeHousing;
import forestry.api.apiculture.IBeeHousingInventory;
import forestry.api.apiculture.IBeeListener;
import forestry.api.apiculture.IBeeModifier;
import forestry.api.apiculture.IBeekeepingLogic;
import forestry.api.core.IErrorLogic;
import forestry.api.core.IErrorState;
import forestry.api.genetics.IIndividual;
import forestry.apiculture.InventoryBeeHousing;
import forestry.core.access.FakeAccessHandler;

public class VirtualBeeHousing extends VirtualHousing implements IBeeHousing, IBeeModifier {

    /** The virtual housing simulates ideal conditions, so it never reports errors. */
    private static final IErrorLogic NO_ERROR_LOGIC = new IErrorLogic() {

        @Override
        public boolean setCondition(boolean condition, IErrorState errorState) {
            return condition;
        }

        @Override
        public boolean contains(IErrorState state) {
            return false;
        }

        @Override
        public boolean hasErrors() {
            return false;
        }

        @Override
        public void clearErrors() {}

        @Override
        public void writeData(DataOutputStream data) throws IOException {}

        @Override
        public void readData(DataInputStream data) throws IOException {}

        @Override
        public ImmutableSet<IErrorState> getErrorStates() {
            return ImmutableSet.of();
        }
    };

    ArrayList<IBeeModifier> beeModifier = new ArrayList<>();
    private final InventoryBeeHousing beeInventory;

    public VirtualBeeHousing(EntityPlayer player) {
        super(player);
        beeModifier.add(this);
        beeInventory = new InventoryBeeHousing(12, FakeAccessHandler.getInstance());
    }

    @Override
    public float getTerritoryModifier(IBeeGenome genome, float currentModifier) {
        return 1.0f;
    }

    @Override
    public float getMutationModifier(IBeeGenome genome, IBeeGenome mate, float currentModifier) {
        return 1.0f;
    }

    @Override
    public float getLifespanModifier(IBeeGenome genome, IBeeGenome mate, float currentModifier) {
        return 1.0f;
    }

    @Override
    public float getProductionModifier(IBeeGenome genome, float currentModifier) {
        return 1.0f;
    }

    public ItemStack getQueen() {
        return null;
    }

    public ItemStack getDrone() {
        return null;
    }

    public void setQueen(ItemStack itemStack) {
        // ignored
    }

    public void setDrone(ItemStack itemStack) {}

    public boolean canBreed() {
        return true;
    }

    public void wearOutEquipment(int amount) {}

    public void onQueenChange(ItemStack queen) {}

    @Override
    public boolean isSealed() {
        return false;
    }

    @Override
    public boolean isSelfLighted() {
        return false;
    }

    @Override
    public boolean isSunlightSimulated() {
        return false;
    }

    @Override
    public boolean isHellish() {
        return getBiomeId() == BiomeGenBase.hell.biomeID;
    }

    @Override
    public float getFloweringModifier(IBeeGenome genome, float currentModifier) {
        return 1.0f;
    }

    public void onQueenDeath(IBee queen) {}

    public void onPostQueenDeath(IBee queen) {}

    public boolean onPollenRetrieved(IBee queen, IIndividual pollen, boolean isHandled) {
        return false;
    }

    public boolean onEggLaid(IBee queen) {
        return false;
    }

    @Override
    public float getGeneticDecay(IBeeGenome genome, float currentModifier) {
        return 1.0f;
    }

    @Override
    public IErrorLogic getErrorLogic() {
        return NO_ERROR_LOGIC;
    }

    // Ideal conditions: the virtual housing exists to compute mutation chances, which assume the
    // bees can see the sky and are never put into an error state.
    @Override
    public boolean canBlockSeeTheSky() {
        return true;
    }

    // FX are suppressed by parking the coordinates far below the world.
    @Override
    public Vec3 getBeeFXCoordinates() {
        return Vec3.createVectorHelper(0, -100000, 0);
    }

    @Override
    public IBeeHousingInventory getBeeInventory() {
        return beeInventory;
    }

    @Override
    public Iterable<IBeeListener> getBeeListeners() {
        return Collections.emptyList();
    }

    @Override
    public Iterable<IBeeModifier> getBeeModifiers() {
        return beeModifier;
    }

    // The virtual housing has no beekeeping logic; it is only used to compute mutation chances,
    // which never consult the beekeeping logic.
    @Override
    public IBeekeepingLogic getBeekeepingLogic() {
        return null;
    }

    @Override
    public int getBlockLightValue() {
        return 0;
    }

    @Override
    public GameProfile getOwner() {
        return getOwnerName();
    }
}
