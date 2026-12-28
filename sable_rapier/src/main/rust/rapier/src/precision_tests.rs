use crate::collider::LevelCollider;
use crate::dispatcher::SableDispatcher;
use crate::joints::SableJointSet;
use crate::rope::RopeMap;
use crate::scene::{SableManifoldInfoMap, SableSceneData, pack_section_pos};
use crate::voxel_collider::VoxelColliderMap;
use crate::{ActiveLevelColliderInfo, PHYSICS_STATE, PhysicsState};
use marten::level::{ChunkSection, OCTREE_CHUNK_SHIFT, OctreeChunkSection, VoxelColliderData, VoxelPhysicsState};
use marten::octree::SubLevelOctree;
use rapier3d::glamx::{DVec3, IVec3};
use rapier3d::parry::query::{DefaultQueryDispatcher, QueryDispatcher};
use rapier3d::prelude::*;
use std::collections::HashMap;
use std::sync::{Arc, RwLock};

fn simulated_rest_position(x: i32, z: i32) -> DVec3 {
    PHYSICS_STATE.get_or_init(|| {
        let mut collider_map = VoxelColliderMap::new();
        collider_map.voxel_colliders.push(Some(VoxelColliderData {
            collision_boxes: vec![(0.0, 0.0, 0.0, 1.0, 1.0, 1.0)],
            is_fluid: false,
            friction: 1.0,
            volume: 1.0,
            restitution: 0.0,
            contact_events: None,
            contact_method: None,
            dynamic: false,
        }));
        RwLock::new(PhysicsState {
            integration_parameters: IntegrationParameters::default(),
            voxel_collider_map: collider_map,
        })
    });

    let mut terrain_chunk = ChunkSection::new(vec![(0, VoxelPhysicsState::Empty); 4096]);
    terrain_chunk.set_block(x & 15, 0, z & 15, (1, VoxelPhysicsState::Corner));
    let mut dynamic_chunk = ChunkSection::new(vec![(0, VoxelPhysicsState::Empty); 4096]);
    dynamic_chunk.set_block(0, 0, 0, (1, VoxelPhysicsState::Corner));

    let mut terrain_octree = OctreeChunkSection::new();
    terrain_octree.octree.insert(x & 63, 0, z & 63, 1);
    let mut dynamic_octree = SubLevelOctree::new(0);
    dynamic_octree.insert(0, 0, 0, 1);

    let mut info = ActiveLevelColliderInfo::new(ColliderHandle::default());
    info.local_bounds_min = Some(IVec3::ZERO);
    info.local_bounds_max = Some(IVec3::ZERO);
    info.center_of_mass = Some(DVec3::splat(0.5));
    info.octree = Some(dynamic_octree);
    info.chunk_map = Some(HashMap::from([(pack_section_pos(0, 0, 0), dynamic_chunk)]));

    let data = Arc::new(RwLock::new(SableSceneData {
        main_level_chunks: HashMap::from([(pack_section_pos(x >> 4, 0, z >> 4), terrain_chunk)]),
        octree_chunks: HashMap::from([(
            pack_section_pos(x >> OCTREE_CHUNK_SHIFT, 0, z >> OCTREE_CHUNK_SHIFT),
            terrain_octree,
        )]),
        joint_set: SableJointSet::new(),
        rope_map: RopeMap::default(),
        level_colliders: HashMap::from([(1, info)]),
        rigid_bodies: HashMap::new(),
    }));
    let dispatcher = SableDispatcher {
        sable_data: data,
        manifold_info_map: Arc::new(SableManifoldInfoMap::default()),
    };

    let mut pipeline = PhysicsPipeline::new();
    let mut islands = IslandManager::new();
    let mut broad_phase = DefaultBroadPhase::new();
    let mut narrow_phase = NarrowPhase::with_query_dispatcher(dispatcher.chain(DefaultQueryDispatcher));
    let mut bodies = RigidBodySet::new();
    let mut colliders = ColliderSet::new();
    let mut joints = ImpulseJointSet::new();
    let mut multibody_joints = MultibodyJointSet::new();
    let mut ccd = CCDSolver::new();
    let body = bodies.insert(
        RigidBodyBuilder::dynamic()
            .translation(DVec3::new(x as f64 + 0.625, 2.0, z as f64 + 0.625))
            .build(),
    );
    colliders.insert(ColliderBuilder::new(SharedShape::new(LevelCollider::new(None, true))).build());
    let mut shape = LevelCollider::new(Some(1), false);
    shape.cached_aabb = Some(Aabb::new(DVec3::splat(-0.5), DVec3::splat(0.5)));
    colliders.insert_with_parent(
        ColliderBuilder::new(SharedShape::new(shape)).mass(1.0).build(),
        body,
        &mut bodies,
    );
    let params = IntegrationParameters { dt: 1.0 / 60.0, ..Default::default() };
    for _ in 0..180 {
        pipeline.step(
            DVec3::new(0.0, -9.81, 0.0), &params, &mut islands, &mut broad_phase,
            &mut narrow_phase, &mut bodies, &mut colliders, &mut joints, &mut multibody_joints,
            &mut ccd, &(), &(),
        );
    }
    let position = bodies[body].translation();
    DVec3::new(position.x - x as f64, position.y, position.z - z as f64)
}

#[test]
fn sublevel_terrain_collision_is_stable_at_large_coordinates() {
    let baseline = simulated_rest_position(0, 0);
    assert!((baseline.y - 1.5).abs() < 0.05, "baseline did not land: {baseline:?}");
    for (x, z) in [(1_000_000, -1_000_000), (29_000_000, -29_000_000), (-29_000_000, 29_000_000)] {
        let position = simulated_rest_position(x, z);
        assert!((position - baseline).length() < 0.01, "at ({x}, {z}): {position:?}, baseline {baseline:?}");
    }
}
