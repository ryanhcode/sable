use jni::objects::JValue;
use jni::signature::{Primitive, ReturnType};
use jni::sys::{jboolean, jdouble, jint};
use jni::{JNIEnv, JavaVM};
use marten::Real;
use marten::level::VoxelColliderData;
use rapier3d::geometry::{Collider, SolverContact};
use rapier3d::glamx::{DVec3, IVec3};
use rapier3d::math::{Pose, Vec3};
use rapier3d::pipeline::{ContactModificationContext, ModifiableContacts, PhysicsHooks};
use std::sync::{Arc, RwLock};

use crate::collider::LevelCollider;
use crate::scene::{
    CallbackCollisionBuffer, ChunkAccess, LevelColliderID, ReportedCallbackCollision,
    SableManifoldInfoMap, SableSceneData,
};

#[derive(Clone)]
pub struct SablePhysicsHooks {
    pub sable_data: Arc<RwLock<SableSceneData>>,
    pub manifold_info_map: Arc<SableManifoldInfoMap>,
    pub reported_callback_collisions: Arc<CallbackCollisionBuffer>,
    pub current_step_vm: Option<Arc<JavaVM>>,
}

impl PhysicsHooks for SablePhysicsHooks {
    fn modify_solver_contacts(&self, context: &mut ContactModificationContext) {
        let ModifiableContacts::Rigid(manifold) = &mut context.contacts else {
            return;
        };

        if !VoxelColliderData::needs_hooks(*manifold.user_data) {
            return;
        }

        let mut remove = false;
        for contact in manifold.solver_contacts.iter_mut() {
            let Some(collider_a) = context.colliders.get(context.collider1) else {
                panic!("No collider A!");
            };

            let Some(collider_b) = context.colliders.get(context.collider2) else {
                panic!("No collider B!");
            };

            let level_collider_a = collider_a.shape().as_shape::<LevelCollider>();
            let level_collider_b = collider_b.shape().as_shape::<LevelCollider>();

            if level_collider_a.is_none() && level_collider_b.is_none() {
                continue;
            }

            let mut tangent_velo = Vec3::ZERO;

            let mut velocity = 0.0;
            let mut friction_multiplier = 1.0;

            if let Some(handle) = context.rigid_body1 {
                let mut velo_1 = context
                    .bodies
                    .get(handle)
                    .unwrap()
                    .velocity_at_point(contact.anchor1);
                velo_1 += self.get_fake_velocity(contact, collider_a, level_collider_a);
                velocity += velo_1.dot(*manifold.normal);
            }
            if let Some(handle) = context.rigid_body2 {
                let mut velo_2 = context
                    .bodies
                    .get(handle)
                    .unwrap()
                    .velocity_at_point(contact.anchor1);
                velo_2 += self.get_fake_velocity(contact, collider_a, level_collider_a);
                velocity -= velo_2.dot(*manifold.normal);
            }

            velocity = velocity.abs();

            let mut restitution: Real = 0.0;

            let manifold_index = (*manifold.user_data >> 1) as usize;

            if let Some(level_collider_a) = level_collider_a {
                let (add_velo, remove_a, friction_mult, block_restitution) = self
                    .handle_block_params(
                        collider_a.position(),
                        collider_a,
                        Some(level_collider_a),
                        &contact.anchor1,
                        velocity,
                        manifold_index,
                        true,
                    );
                tangent_velo += add_velo;
                remove |= remove_a;
                friction_multiplier *= friction_mult;
                restitution = restitution.max(block_restitution);
            }

            if let Some(level_collider_b) = level_collider_b {
                let (add_velo, remove_b, friction_mult, block_restitution) = self
                    .handle_block_params(
                        collider_b.position(),
                        collider_b,
                        Some(level_collider_b),
                        &contact.anchor1,
                        velocity,
                        manifold_index,
                        false,
                    );
                tangent_velo -= add_velo;
                remove |= remove_b;
                friction_multiplier *= friction_mult;
                restitution = restitution.max(block_restitution);
            }

            tangent_velo -= *manifold.normal * tangent_velo.dot(*manifold.normal);

            contact.tangent_velocity = tangent_velo;

            *manifold.friction *= friction_multiplier;
            *manifold.restitution = manifold.restitution.max(restitution);
        }

        if remove {
            manifold.solver_contacts.clear()
        }
    }
}

impl SablePhysicsHooks {
    fn get_fake_velocity(
        &self,
        contact: &SolverContact,
        collider_a: &Collider,
        level_collider_a: Option<&LevelCollider>,
    ) -> Vec3 {
        if let Some(level_collider_a) = level_collider_a
            && level_collider_a.id.is_some()
        {
            let sable_data = self.sable_data.read().unwrap();

            let collider_info =
                &sable_data.level_colliders[&(level_collider_a.id.unwrap() as LevelColliderID)];

            if let Some(fake_velo) = collider_info.fake_velocities {
                let transform = collider_a.position();
                return transform.transform_vector(fake_velo.velocity_at_point(
                    transform.inverse_transform_point(contact.anchor1),
                    Vec3::ZERO,
                ));
            };
        }
        Vec3::ZERO
    }

    fn handle_block_params(
        &self,
        isometry: &Pose,
        _collider: &Collider,
        level_collider: Option<&LevelCollider>,
        global_point: &Vec3,
        velocity: Real,
        manifold_index: usize,
        body_a: bool,
    ) -> (Vec3, bool, Real, Real) {
        let state = crate::get_physics_state();

        let (mut tangent_velo, center_of_mass, skip_contact_events) = {
            let sable_data = self.sable_data.read().unwrap();
            let collider_info =
                level_collider.and_then(|lc| lc.id.map(|id| &sable_data.level_colliders[&(id)]));

            let mut tangent_velo = Vec3::ZERO;
            if let Some(fake_velo) = collider_info.and_then(|info| info.fake_velocities) {
                tangent_velo += isometry.transform_vector(fake_velo.velocity_at_point(
                    isometry.inverse_transform_point(*global_point),
                    Vec3::ZERO,
                ));
            }

            let center_of_mass = collider_info.map_or(DVec3::ZERO, |b| b.center_of_mass.unwrap());
            let skip_contact_events = collider_info.is_some_and(|info| info.has_own_chunks());

            (tangent_velo, center_of_mass, skip_contact_events)
        };

        let Some(manifold_info) = self.manifold_info_map.list.get(&manifold_index) else {
            return (tangent_velo, false, 1.0, 0.0);
        };

        let (block_coord, block_id, other_block_coord, has_other_block) = if body_a {
            (
                manifold_info.pos_a,
                manifold_info.col_a as u32,
                manifold_info.pos_b,
                manifold_info.col_b != 0,
            )
        } else {
            (
                manifold_info.pos_b,
                manifold_info.col_b as u32,
                manifold_info.pos_a,
                manifold_info.col_a != 0,
            )
        };

        let local = isometry.inverse_transform_point(*global_point);
        let block_coord_d: DVec3 = local.as_dvec3() + center_of_mass;

        if block_id == 0 {
            return (tangent_velo, false, 1.0, 0.0);
        }

        let voxel_collider_data = &state
            .voxel_collider_map
            .voxel_colliders
            .get((block_id - 1) as usize);

        let mut friction_multiplier = 1.0;
        let mut restitution = 0.0;

        if voxel_collider_data.is_none() {
            return (tangent_velo, false, friction_multiplier, restitution);
        }

        let voxel_collider_data = voxel_collider_data.unwrap().as_ref().unwrap();
        friction_multiplier *= voxel_collider_data.friction;
        restitution = voxel_collider_data.restitution;

        if voxel_collider_data.dynamic {
            let sable_data = self.sable_data.read().unwrap();
            let collider_info =
                level_collider.and_then(|lc| lc.id.map(|id| &sable_data.level_colliders[&(id)]));

            let chunk_access: &dyn ChunkAccess = if let Some(info) = collider_info
                && info.has_own_chunks()
            {
                info
            } else {
                &*sable_data
            };

            if let Some(chunk) =
                chunk_access.get_chunk(block_coord.x >> 4, block_coord.y >> 4, block_coord.z >> 4)
                && let Some(dynamic_info) = chunk.get_dynamic_collider_info(
                    block_coord.x & 15,
                    block_coord.y & 15,
                    block_coord.z & 15,
                )
                && let Some(moving_surfaces) = &dynamic_info.moving_surfaces
            {
                let local_collision_pos = (block_coord_d - block_coord.as_dvec3()).as_vec3();

                for surface in moving_surfaces {
                    let surface_normal =
                        Vec3::new(surface.normal_x, surface.normal_y, surface.normal_z);

                    if local_collision_pos.dot(surface_normal) >= surface.distance {
                        let motion =
                            Vec3::new(surface.motion_x, surface.motion_y, surface.motion_z);

                        tangent_velo += isometry.transform_vector(motion);
                        break;
                    }
                }
            }
        }

        if skip_contact_events {
            return (tangent_velo, false, friction_multiplier, restitution);
        }

        let mut should_use_callback = true;
        let mut remove_contact = false;

        if let Some(settings) = voxel_collider_data.velocity_settings {
            if velocity > settings.min_velocity {
                should_use_callback = true;
                remove_contact = true;
            }
        }

        if should_use_callback {
            if voxel_collider_data.contact_events.is_none() {
                return (
                    tangent_velo,
                    remove_contact,
                    friction_multiplier,
                    restitution,
                );
            }

            if voxel_collider_data.contact_method.is_none() {
                panic!("No contact method!");
            }

            let mut lock = self.reported_callback_collisions.0.lock().unwrap();
            lock.push(ReportedCallbackCollision {
                local_block_a: block_coord,
                local_block_b: if has_other_block {
                    Some(other_block_coord)
                } else {
                    None
                },
                local_impact_point: block_coord_d,
                impact_velocity: velocity as f64,
                block_id,
            });
        }

        (
            tangent_velo,
            remove_contact,
            friction_multiplier,
            restitution,
        )
    }
}

pub fn run_collision_callbacks(env: &mut JNIEnv, collisions: &mut Vec<ReportedCallbackCollision>) {
    if collisions.is_empty() {
        return;
    }

    let state = crate::get_physics_state();

    for collision in collisions.drain(..) {
        let Some(Some(voxel_collider_data)) = state
            .voxel_collider_map
            .voxel_colliders
            .get((collision.block_id - 1) as usize)
        else {
            continue;
        };

        let Some(contact_events) = voxel_collider_data.contact_events.as_ref() else {
            continue;
        };

        let Some(method) = voxel_collider_data.contact_method.as_ref() else {
            continue;
        };

        let other_block_coord = collision.local_block_b.unwrap_or(IVec3::ZERO);
        let has_other_block = collision.local_block_b.is_some();

        let args = [
            JValue::Int(collision.local_block_a.x as jint).as_jni(),
            JValue::Int(collision.local_block_a.y as jint).as_jni(),
            JValue::Int(collision.local_block_a.z as jint).as_jni(),
            JValue::Int(other_block_coord.x as jint).as_jni(),
            JValue::Int(other_block_coord.y as jint).as_jni(),
            JValue::Int(other_block_coord.z as jint).as_jni(),
            JValue::Double(collision.local_impact_point.x as jdouble).as_jni(),
            JValue::Double(collision.local_impact_point.y as jdouble).as_jni(),
            JValue::Double(collision.local_impact_point.z as jdouble).as_jni(),
            JValue::Double(collision.impact_velocity as jdouble).as_jni(),
            JValue::Bool(has_other_block as jboolean).as_jni(),
        ];

        unsafe {
            env.call_method_unchecked(
                contact_events,
                method,
                ReturnType::Primitive(Primitive::Void),
                &args,
            )
        }
        .unwrap();
    }
}
