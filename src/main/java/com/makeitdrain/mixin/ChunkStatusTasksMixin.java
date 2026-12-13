package com.makeitdrain.mixin;

import com.makeitdrain.worldgen.WorldgenDrainer;
import java.util.concurrent.CompletableFuture;
import net.minecraft.world.level.chunk.ChunkAccess;
//? if <1.20.6 {
/*import com.mojang.datafixers.util.Either;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Function;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;*/
//?} elif <1.21 {
/*import java.util.List;
import java.util.concurrent.Executor;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import net.minecraft.world.level.chunk.status.ToFullChunk;
import net.minecraft.world.level.chunk.status.WorldGenContext;*/
//?} else {
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.WorldGenContext;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//? if <1.20.6 {
/*@Mixin(ChunkStatus.class)*/
//?} else {
@Mixin(ChunkStatusTasks.class)
//?}
public abstract class ChunkStatusTasksMixin {

    //? if <1.20.6 {
    /*@Inject(
        method = "generate(Ljava/util/concurrent/Executor;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;Lnet/minecraft/server/level/ThreadedLevelLightEngine;Ljava/util/function/Function;Ljava/util/List;)Ljava/util/concurrent/CompletableFuture;",
        at = @At("HEAD")
    )
    private void makeitdrain$onGenerate(
        Executor executor,
        ServerLevel level,
        ChunkGenerator generator,
        StructureTemplateManager structureTemplateManager,
        ThreadedLevelLightEngine lightEngine,
        Function<ChunkAccess, CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> fullChunkConverter,
        List<ChunkAccess> chunks,
        CallbackInfoReturnable<CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>>> cir
    ) {
        if (chunks == null || chunks.isEmpty()) {
            return;
        }
        ChunkAccess centerChunk = chunks.get(chunks.size() / 2);
        ChunkStatus self = (ChunkStatus) (Object) this;
        if (self == ChunkStatus.LIGHT) {
            WorldgenDrainer.drainBeforeLight(level, chunks, centerChunk);
        } else if (self == ChunkStatus.FULL) {
            WorldgenDrainer.drainBeforeFull(level, chunks, centerChunk);
        }
    }*/
    //?} elif <1.21 {
    /*@Inject(
        method = "generateLight(Lnet/minecraft/world/level/chunk/status/WorldGenContext;Lnet/minecraft/world/level/chunk/status/ChunkStatus;Ljava/util/concurrent/Executor;Lnet/minecraft/world/level/chunk/status/ToFullChunk;Ljava/util/List;Lnet/minecraft/world/level/chunk/ChunkAccess;)Ljava/util/concurrent/CompletableFuture;",
        at = @At("HEAD")
    )
    private static void makeitdrain$onGenerateLight(
        WorldGenContext context,
        ChunkStatus status,
        Executor executor,
        ToFullChunk toFullChunk,
        List<ChunkAccess> chunks,
        ChunkAccess chunk,
        CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir
    ) {
        WorldgenDrainer.drainBeforeLight(context.level(), chunks, chunk);
    }

    @Inject(
        method = "generateFull(Lnet/minecraft/world/level/chunk/status/WorldGenContext;Lnet/minecraft/world/level/chunk/status/ChunkStatus;Ljava/util/concurrent/Executor;Lnet/minecraft/world/level/chunk/status/ToFullChunk;Ljava/util/List;Lnet/minecraft/world/level/chunk/ChunkAccess;)Ljava/util/concurrent/CompletableFuture;",
        at = @At("HEAD")
    )
    private static void makeitdrain$onGenerateFull(
        WorldGenContext context,
        ChunkStatus status,
        Executor executor,
        ToFullChunk toFullChunk,
        List<ChunkAccess> chunks,
        ChunkAccess chunk,
        CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir
    ) {
        WorldgenDrainer.drainBeforeFull(context.level(), chunks, chunk);
    }*/
    //?} else {
    @Inject(
        method = "light(Lnet/minecraft/world/level/chunk/status/WorldGenContext;Lnet/minecraft/world/level/chunk/status/ChunkStep;Lnet/minecraft/util/StaticCache2D;Lnet/minecraft/world/level/chunk/ChunkAccess;)Ljava/util/concurrent/CompletableFuture;",
        at = @At("HEAD")
    )
    private static void makeitdrain$onLight(
        WorldGenContext context,
        ChunkStep step,
        StaticCache2D<GenerationChunkHolder> cache,
        ChunkAccess chunk,
        CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir
    ) {
        WorldgenDrainer.drainBeforeLight(context.level(), cache, chunk);
    }

    @Inject(
        method = "full(Lnet/minecraft/world/level/chunk/status/WorldGenContext;Lnet/minecraft/world/level/chunk/status/ChunkStep;Lnet/minecraft/util/StaticCache2D;Lnet/minecraft/world/level/chunk/ChunkAccess;)Ljava/util/concurrent/CompletableFuture;",
        at = @At("HEAD")
    )
    private static void makeitdrain$onFull(
        WorldGenContext context,
        ChunkStep step,
        StaticCache2D<GenerationChunkHolder> cache,
        ChunkAccess chunk,
        CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir
    ) {
        WorldgenDrainer.drainBeforeFull(context.level(), cache, chunk);
    }
    //?}
}
