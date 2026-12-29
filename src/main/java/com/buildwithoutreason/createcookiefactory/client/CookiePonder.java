package com.buildwithoutreason.createcookiefactory.client;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The guide to Fortune Cookies. tools/generate-data.py builds the scenes' blocks and copies their titles and texts into the language file. */
final class CookiePonder implements PonderPlugin {
    @Override
    public String getModId() {
        return CreateCookieFactory.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(CookieItems.RAW_FORTUNE_COOKIE.getId(), CookieItems.FORTUNE_COOKIE.getId())
                .addStoryBoard("fortune_cookie/writing", CookiePonder::writing)
                .addStoryBoard("fortune_cookie/baking", CookiePonder::baking);
    }

    private static void writing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("fortune_cookie_writing", "Writing a Fortune Cookie");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);
        BlockPos depot = util.grid().at(2, 1, 2);
        BlockPos deployer = util.grid().at(2, 3, 2);
        Selection arm = util.select().position(deployer);
        scene.world().showSection(util.select().position(depot), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(2, 1, 3, 2, 3, 5), Direction.NORTH);
        scene.idle(5);
        scene.world().showSection(arm, Direction.DOWN);
        scene.idle(15);

        ItemStack dough = new ItemStack(CookieItems.COOKIE_DOUGH.get());
        ItemStack paper = new ItemStack(Items.PAPER);
        ItemStack raw = new ItemStack(CookieItems.RAW_FORTUNE_COOKIE.get(), 4);
        Vec3 armSide = util.vector().blockSurface(deployer, Direction.WEST);
        Vec3 onDepot = util.vector().topOf(depot).add(0, 0.2, 0);

        scene.overlay().showText(70).attachKeyFrame().pointAt(armSide).placeNearTarget()
                .text("Give a Deployer some paper and put cookie dough on a Depot below it");
        scene.idle(20);
        scene.overlay().showControls(util.vector().topOf(deployer), Pointing.DOWN, 25).withItem(paper);
        hold(scene, arm, paper);
        scene.idle(30);
        scene.overlay().showControls(onDepot, Pointing.RIGHT, 25).withItem(dough);
        scene.world().createItemOnBeltLike(depot, Direction.NORTH, dough);
        scene.idle(35);
        press(scene, arm, deployer, depot, ItemStack.EMPTY, raw);
        scene.overlay().showText(60).pointAt(onDepot).placeNearTarget()
                .text("It folds the paper into four Raw Fortune Cookies");
        scene.idle(75);

        scene.overlay().showText(80).attachKeyFrame().pointAt(onDepot).placeNearTarget()
                .text("Take the raw cookies and use them to write your message");
        scene.idle(10);
        scene.overlay().showControls(onDepot, Pointing.RIGHT, 50).rightClick().withItem(raw);
        scene.world().removeItemsFromBelt(depot);
        scene.idle(85);
        scene.overlay().showText(60).pointAt(onDepot).placeNearTarget()
                .text("If you write nothing, the message stays empty");
        scene.idle(75);

        ItemStack named = paper.copy();
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Hello!"));
        scene.overlay().showText(90).attachKeyFrame().pointAt(armSide).placeNearTarget()
                .text("To write many at once, name the paper in an Anvil. Its name becomes the message");
        scene.idle(20);
        scene.overlay().showControls(util.vector().topOf(deployer), Pointing.DOWN, 40).withItem(named);
        hold(scene, arm, named);
        scene.idle(30);
        scene.world().createItemOnBeltLike(depot, Direction.NORTH, dough);
        scene.idle(20);
        press(scene, arm, deployer, depot, ItemStack.EMPTY, raw);
        scene.idle(40);
        scene.markAsFinished();
    }

    private static void baking(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("fortune_cookie_baking", "Baking a Fortune Cookie");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);
        BlockPos depot = util.grid().at(1, 1, 2);
        BlockPos fire = util.grid().at(2, 1, 2);
        scene.world().showSection(util.select().fromTo(3, 1, 2, 5, 1, 2), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(fire), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(depot), Direction.DOWN);
        scene.idle(15);

        ItemStack raw = new ItemStack(CookieItems.RAW_FORTUNE_COOKIE.get(), 4);
        ItemStack baked = new ItemStack(CookieItems.FORTUNE_COOKIE.get(), 4);
        Vec3 onDepot = util.vector().topOf(depot).add(0, 0.2, 0);

        scene.world().createItemOnBeltLike(depot, Direction.NORTH, raw);
        scene.overlay().showText(80).attachKeyFrame().pointAt(onDepot).placeNearTarget()
                .text("Bake the raw cookies with an Encased Fan blowing through fire");
        scene.idle(20);
        scene.effects().emitParticles(onDepot, scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, Vec3.ZERO), 0.5F, 60);
        scene.idle(70);
        putOn(scene, util.select().position(depot), baked);
        scene.overlay().showText(80).attachKeyFrame().pointAt(onDepot).placeNearTarget()
                .text("The message is now sealed inside and can't be changed");
        scene.idle(95);
        scene.overlay().showText(70).pointAt(onDepot).placeNearTarget()
                .text("Eat the cookie to read it");
        scene.overlay().showControls(onDepot, Pointing.DOWN, 50).rightClick().withItem(baked);
        scene.idle(80);
        scene.markAsFinished();
    }

    private static void press(CreateSceneBuilder scene, Selection arm, BlockPos deployer, BlockPos depot, ItemStack left, ItemStack result) {
        scene.world().moveDeployer(deployer, 1, 25);
        scene.idle(26);
        scene.world().removeItemsFromBelt(depot);
        scene.world().createItemOnBeltLike(depot, Direction.UP, result);
        hold(scene, arm, left);
        scene.world().moveDeployer(deployer, -1, 25);
        scene.idle(26);
    }

    private static void hold(CreateSceneBuilder scene, Selection arm, ItemStack stack) {
        scene.world().modifyBlockEntityNBT(arm, DeployerBlockEntity.class,
                nbt -> nbt.put("HeldItem", stack.saveOptional(scene.world().getHolderLookupProvider())));
    }

    private static void putOn(CreateSceneBuilder scene, Selection depot, ItemStack stack) {
        scene.world().modifyBlockEntityNBT(depot, DepotBlockEntity.class,
                nbt -> nbt.put("HeldItem", new TransportedItemStack(stack).serializeNBT(scene.world().getHolderLookupProvider())));
    }
}
