/*
 * Part of Pupil, based on Sodium by CaffeineMC. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.render.chunk.region;

import dev.cornea.pupil.client.SodiumClientMod;
import dev.cornea.pupil.client.gl.arena.GlBufferSegment;
import dev.cornea.pupil.client.gl.attribute.GlVertexAttributeBinding;
import dev.cornea.pupil.client.gl.buffer.GlBufferUsage;
import dev.cornea.pupil.client.gl.buffer.GlMutableBuffer;
import dev.cornea.pupil.client.gl.buffer.VertexData;
import dev.cornea.pupil.client.gl.device.CommandList;
import dev.cornea.pupil.client.gl.device.DrawCommandList;
import dev.cornea.pupil.client.gl.device.RenderDevice;
import dev.cornea.pupil.client.gl.tessellation.GlPrimitiveType;
import dev.cornea.pupil.client.gl.tessellation.GlTessellation;
import dev.cornea.pupil.client.gl.tessellation.TessellationBinding;
import dev.cornea.pupil.client.model.vertex.type.ChunkVertexType;
import dev.cornea.pupil.client.render.chunk.ChunkCameraContext;
import dev.cornea.pupil.client.render.chunk.ChunkRenderContainer;
import dev.cornea.pupil.client.render.chunk.compile.ChunkBuildResult;
import dev.cornea.pupil.client.render.chunk.data.ChunkMeshData;
import dev.cornea.pupil.client.render.chunk.data.ChunkRenderData;
import dev.cornea.pupil.client.render.chunk.format.ChunkMeshAttribute;
import dev.cornea.pupil.client.render.chunk.lists.ChunkRenderListIterator;
import dev.cornea.pupil.client.render.chunk.passes.BlockRenderPass;
import dev.cornea.pupil.client.render.chunk.shader.ChunkRenderShaderBackend;
import dev.cornea.pupil.client.render.chunk.shader.ChunkShaderBindingPoints;
import it.unimi.dsi.fastutil.longs.Long2ReferenceOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.SectionPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Draws all visible chunk sections of a {@link RenderRegion} with a single call to glMultiDrawElementsBaseVertex. That's
 * part of OpenGL 3.2, so unlike indirect drawing, it works on macOS, and on every Windows driver that can run the game.
 */
public class RegionChunkRenderBackend extends ChunkRenderShaderBackend<RegionGraphicsState> {
    private final Long2ReferenceOpenHashMap<RenderRegion> regions = new Long2ReferenceOpenHashMap<>();
    private final ObjectArrayList<RenderRegion> visibleRegions = new ObjectArrayList<>();
    private final GlMutableBuffer uploadBuffer;
    private final RenderDevice device;

    private int lastDrawCalls;
    private int frameNumber;

    public RegionChunkRenderBackend(RenderDevice device, ChunkVertexType vertexType) {
        super(vertexType);

        this.device = device;

        try (CommandList commands = device.createCommandList()) {
            this.uploadBuffer = commands.createMutableBuffer(GlBufferUsage.GL_STREAM_COPY);
        }
    }

    private RenderRegion getOrCreateRegion(ChunkRenderContainer<?> render) {
        int x = RenderRegion.toRegionX(render.getChunkX());
        int y = RenderRegion.toRegionY(render.getChunkY());
        int z = RenderRegion.toRegionZ(render.getChunkZ());
        long key = SectionPos.asLong(x, y, z);

        RenderRegion region = this.regions.get(key);

        if (region == null) {
            region = new RenderRegion(this.device, x, y, z, this::getFrameNumber);
            this.regions.put(key, region);
        }

        return region;
    }

    private int getFrameNumber() {
        return this.frameNumber;
    }

    @Override
    public void upload(CommandList commands, Iterator<ChunkBuildResult<RegionGraphicsState>> queue) {
        boolean uploaded = false;

        while (queue.hasNext()) {
            ChunkBuildResult<RegionGraphicsState> result = queue.next();
            ChunkRenderContainer<RegionGraphicsState> render = result.render;
            if (!render.acceptUpload(result.generation)) {
                continue;
            }
            ChunkRenderData data = result.data;

            for (BlockRenderPass pass : BlockRenderPass.VALUES) {
                RegionGraphicsState previous = render.getGraphicsState(pass);

                // Free the old mesh first, so that the new one can take its place
                if (previous != null) {
                    previous.delete(commands);
                }

                ChunkMeshData mesh = data.getMesh(pass);

                if (!mesh.hasVertexData()) {
                    render.setGraphicsState(pass, null);
                    continue;
                }

                VertexData vertices = mesh.takeVertexData();
                RenderRegion region = this.getOrCreateRegion(render);

                // Through another buffer, because writing to one that is being drawn from makes drivers wait
                region.getArena().flushDeferred(this.frameNumber);
                commands.uploadData(this.uploadBuffer, vertices);
                GlBufferSegment segment = region.getArena().upload(commands, this.uploadBuffer, vertices.buffer.limit());
                uploaded = true;

                render.setGraphicsState(pass, new RegionGraphicsState(render, region, segment, mesh, this.vertexFormat.getStride()));
            }

            render.setData(data);
        }

        if (uploaded) {
            commands.invalidateBuffer(this.uploadBuffer);
        }
    }

    @Override
    public void render(CommandList commands, ChunkRenderListIterator<RegionGraphicsState> sections, ChunkCameraContext camera, boolean translucent) {
        if (!translucent) {
            this.frameNumber++;
        }

        while (sections.hasNext()) {
            RegionGraphicsState section = sections.getGraphicsState();
            RenderRegion region = section.getRegion();
            DrawBatch batch = region.getBatch();
            boolean wasEmpty = batch.isEmpty();

            section.draw(batch, sections.getVisibleFaces());

            if (wasEmpty && !batch.isEmpty()) {
                this.visibleRegions.add(region);
            }

            sections.advance();
        }

        if (translucent) {
            // The sections inside of each region are already in the right order
            this.visibleRegions.sort((a, b) -> Integer.compare(
                    b.getDistance(camera.blockOriginX, camera.blockOriginY, camera.blockOriginZ),
                    a.getDistance(camera.blockOriginX, camera.blockOriginY, camera.blockOriginZ)));
        }

        boolean multiDraw = SodiumClientMod.options().advanced.useChunkMultidraw;

        DrawCommandList drawCommands = null;
        try {
            for (RenderRegion region : this.visibleRegions) {
                GlTessellation tessellation = region.getTessellation();

                if (tessellation == null) {
                    tessellation = this.createTessellation(commands, region);
                    region.setTessellation(commands, tessellation);
                }

                this.activeProgram.setRegionOffset(
                        camera.getChunkModelOffset(region.getOriginX(), camera.blockOriginX, camera.originX),
                        camera.getChunkModelOffset(region.getOriginY(), camera.blockOriginY, camera.originY),
                        camera.getChunkModelOffset(region.getOriginZ(), camera.blockOriginZ, camera.originZ));

                drawCommands = commands.beginTessellating(tessellation);
                drawCommands.drawQuads(region.getBatch(), multiDraw);

                region.getBatch().clear();
            }
        } finally {
            if (drawCommands != null) {
                drawCommands.close();
            }
        }

        this.lastDrawCalls = this.visibleRegions.size();
        this.visibleRegions.clear();
    }

    private GlTessellation createTessellation(CommandList commands, RenderRegion region) {
        return commands.createTessellation(GlPrimitiveType.QUADS, new TessellationBinding[] {
                new TessellationBinding(region.getArena().getBuffer(), new GlVertexAttributeBinding[] {
                        new GlVertexAttributeBinding(ChunkShaderBindingPoints.POSITION, this.vertexFormat.getAttribute(ChunkMeshAttribute.POSITION)),
                        new GlVertexAttributeBinding(ChunkShaderBindingPoints.COLOR, this.vertexFormat.getAttribute(ChunkMeshAttribute.COLOR)),
                        new GlVertexAttributeBinding(ChunkShaderBindingPoints.TEX_COORD, this.vertexFormat.getAttribute(ChunkMeshAttribute.TEXTURE)),
                        new GlVertexAttributeBinding(ChunkShaderBindingPoints.LIGHT_COORD, this.vertexFormat.getAttribute(ChunkMeshAttribute.LIGHT))
                })
        });
    }

    /** Frees the memory of regions that the player left behind. */
    @Override
    public void cleanUp(CommandList commands) {
        Iterator<RenderRegion> iterator = this.regions.values().iterator();

        while (iterator.hasNext()) {
            RenderRegion region = iterator.next();
            region.getArena().flushDeferred(this.frameNumber);

            if (region.getArena().isEmpty()) {
                region.delete(commands);
                iterator.remove();
            }
        }
    }

    @Override
    public void delete() {
        super.delete();

        try (CommandList commands = this.device.createCommandList()) {
            for (RenderRegion region : this.regions.values()) {
                region.delete(commands);
            }

            commands.deleteBuffer(this.uploadBuffer);
        }

        this.regions.clear();
    }

    @Override
    public Class<RegionGraphicsState> getGraphicsStateType() {
        return RegionGraphicsState.class;
    }

    @Override
    public String getRendererName() {
        return "Regions";
    }

    @Override
    public List<String> getDebugStrings() {
        long memory = 0;

        for (RenderRegion region : this.regions.values()) {
            memory += region.getArena().getCapacity();
        }

        List<String> strings = new ArrayList<>();
        Collections.addAll(strings, "Regions: " + this.regions.size() + " (" + this.lastDrawCalls + " drawn last)",
                "Terrain Memory: " + memory / 1024 / 1024 + " MiB");

        return strings;
    }
}
