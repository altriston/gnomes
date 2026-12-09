package com.gnomemod.gnomes.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import com.gnomemod.gnomes.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A small friendly gnome. Peaceful until hit - then every gnome nearby attacks.
 * Give it the flower it asks for to open the trade window.
 */
public class GnomeEntity extends AbstractVillager {
    private static final EntityDataAccessor<String> DATA_FLOWER =
            SynchedEntityData.defineId(GnomeEntity.class, EntityDataSerializers.STRING);

    /** How long (ticks) a gnome keeps trading after receiving its flower. 24000 = 1 Minecraft day. */
    private static final int TRADE_UNLOCK_TICKS = 24000;

    /** Price of Magic Pollen (emeralds). */
    private static final int POLLEN_PRICE = 5;

    private static final List<Item> FLOWERS = List.of(
            Items.DANDELION, Items.POPPY, Items.BLUE_ORCHID, Items.ALLIUM, Items.AZURE_BLUET,
            Items.RED_TULIP, Items.ORANGE_TULIP, Items.WHITE_TULIP, Items.PINK_TULIP,
            Items.OXEYE_DAISY, Items.CORNFLOWER, Items.LILY_OF_THE_VALLEY);

    private int unlockTicks = 0;
    @Nullable
    private BlockPos homePos;

    public GnomeEntity(EntityType<? extends GnomeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    // ------------------------------------------------------------ AI

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.8));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        // peaceful by default; when hurt, alert every gnome around
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    // ------------------------------------------------------------ data

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FLOWER, "minecraft:poppy");
    }

    public Item getWantedFlower() {
        ResourceLocation id = ResourceLocation.tryParse(this.entityData.get(DATA_FLOWER));
        if (id == null) {
            return Items.POPPY;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR ? Items.POPPY : item;
    }

    private void setWantedFlower(Item item) {
        this.entityData.set(DATA_FLOWER, BuiltInRegistries.ITEM.getKey(item).toString());
    }

    public void setHome(BlockPos pos) {
        this.homePos = pos;
        this.restrictTo(pos, 24);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("WantedFlower", this.entityData.get(DATA_FLOWER));
        tag.putInt("UnlockTicks", this.unlockTicks);
        if (this.homePos != null) {
            tag.putInt("HomeX", this.homePos.getX());
            tag.putInt("HomeY", this.homePos.getY());
            tag.putInt("HomeZ", this.homePos.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("WantedFlower")) {
            this.entityData.set(DATA_FLOWER, tag.getString("WantedFlower"));
        }
        this.unlockTicks = tag.getInt("UnlockTicks");
        if (tag.contains("HomeX")) {
            this.setHome(new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ")));
        }
    }

    // ------------------------------------------------------------ spawning / gear

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        if (spawnGroupData == null) {
            spawnGroupData = new AgeableMob.AgeableMobGroupData(false);
        }
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        RandomSource random = level.getRandom();
        this.setWantedFlower(FLOWERS.get(random.nextInt(FLOWERS.size())));
        this.populateDefaultEquipmentSlots(random, difficulty);
        if (this.homePos == null) {
            this.setHome(this.blockPosition());
        }
        return result;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        // random weapon: stone spear or stone axe
        Item weapon = random.nextBoolean() ? ModItems.STONE_SPEAR.get() : Items.STONE_AXE;
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }

    @Override
    public boolean isBaby() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    // ------------------------------------------------------------ interaction / trading

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !this.isAlive() || this.getTradingPlayer() != null) {
            return super.mobInteract(player, hand);
        }
        // an angry gnome does not trade
        if (this.getTarget() != null) {
            return InteractionResult.PASS;
        }

        ItemStack held = player.getItemInHand(hand);
        boolean unlocked = this.unlockTicks > 0;

        if (!unlocked && held.is(this.getWantedFlower())) {
            if (!this.level().isClientSide) {
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                this.unlockTicks = TRADE_UNLOCK_TICKS;
                ((ServerLevel) this.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        this.getX(), this.getY() + 0.8, this.getZ(), 8, 0.3, 0.3, 0.3, 0.0);
                this.playSound(SoundEvents.VILLAGER_YES, 1.0F, this.getVoicePitch());
                this.startTrading(player);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (unlocked) {
            if (!this.level().isClientSide) {
                this.startTrading(player);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        // doesn't have the right flower: tell the player what the gnome wants
        if (!this.level().isClientSide) {
            Component flower = new ItemStack(this.getWantedFlower()).getHoverName();
            player.displayClientMessage(Component.translatable("message.gnomes.wants_flower", flower), true);
            this.playSound(SoundEvents.VILLAGER_TRADE, 1.0F, this.getVoicePitch());
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    private void startTrading(Player player) {
        this.setTradingPlayer(player);
        this.openTradingScreen(player, this.getDisplayName(), 1);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide && this.unlockTicks > 0) {
            this.unlockTicks--;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // being hit closes the trade window right away
        if (!this.level().isClientSide && this.getTradingPlayer() != null && source.getEntity() != null) {
            this.setTradingPlayer(null);
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = this.getOffers();

        // Magic Pollen is always for sale
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, POLLEN_PRICE),
                new ItemStack(ModItems.MAGIC_POLLEN.get(), 1), 4, 10, 0.05F));

        // building materials - each gnome offers 5 random deals
        List<MerchantOffer> pool = new ArrayList<>();
        pool.add(offer(Items.BROWN_MUSHROOM, 4, Items.DARK_OAK_PLANKS, 16));
        pool.add(offer(Items.RED_MUSHROOM, 4, Items.SPRUCE_PLANKS, 16));
        pool.add(offer(Items.SWEET_BERRIES, 8, Items.STONE_BRICKS, 16));
        pool.add(offer(Items.APPLE, 3, Items.COBBLESTONE, 24));
        pool.add(offer(Items.WHEAT_SEEDS, 8, Items.BRICKS, 12));
        pool.add(offer(Items.STICK, 10, Items.DARK_OAK_LOG, 8));
        pool.add(offer(Items.EMERALD, 1, Items.MUSHROOM_STEM, 12));
        pool.add(offer(Items.EMERALD, 1, Items.RED_MUSHROOM_BLOCK, 8));
        pool.add(offer(Items.EMERALD, 1, Items.BROWN_MUSHROOM_BLOCK, 8));
        pool.add(offer(Items.EMERALD, 1, Items.GLASS, 10));
        pool.add(offer(Items.EMERALD, 2, Items.TERRACOTTA, 16));
        pool.add(offer(Items.CLAY_BALL, 6, Items.MOSS_BLOCK, 8));
        pool.add(offer(Items.COAL, 4, Items.SPRUCE_LOG, 16));
        pool.add(offer(Items.BONE_MEAL, 8, Items.MUD_BRICKS, 12));
        pool.add(offer(Items.EMERALD, 2, Items.LANTERN, 3));
        Collections.shuffle(pool, new java.util.Random(this.random.nextLong()));
        for (int i = 0; i < 5 && i < pool.size(); i++) {
            offers.add(pool.get(i));
        }
    }

    private static MerchantOffer offer(Item cost, int costCount, Item result, int resultCount) {
        return new MerchantOffer(new ItemCost(cost, costCount), new ItemStack(result, resultCount), 8, 5, 0.05F);
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            int xp = 3 + this.random.nextInt(4);
            this.level().addFreshEntity(new ExperienceOrb(this.level(), this.getX(), this.getY() + 0.5, this.getZ(), xp));
        }
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    // ------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.5F + (this.random.nextFloat() - this.random.nextFloat()) * 0.1F;
    }
}
