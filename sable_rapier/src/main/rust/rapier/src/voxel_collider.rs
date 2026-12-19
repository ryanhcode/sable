use jni::JNIEnv;
use jni::objects::{JClass, JDoubleArray, JObject};
use jni::sys::{jboolean, jdouble, jint, jlong};
use marten::Real;
use marten::level::{
    DynamicColliderMovingSurface, SableMethodID, VoxelColliderData, VoxelColliderVelocitySettings,
};

use crate::scene::pack_section_pos;
use crate::{get_physics_state_mut, with_handle};

/// The physics data of a blockstate
#[derive(Debug)]
pub struct VoxelColliderMap {
    pub(crate) voxel_colliders: Vec<Option<VoxelColliderData>>,
}

impl VoxelColliderMap {
    pub fn new() -> Self {
        Self {
            voxel_colliders: Vec::new(),
        }
    }

    pub fn get(&self, index: usize) -> Option<&VoxelColliderData> {
        self.voxel_colliders.get(index)?.as_ref()
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_ryanhcode_sable_physics_impl_rapier_Rapier3D_newVoxelCollider<
    'local,
>(
    _env: JNIEnv<'static>,
    _class: JClass<'local>,
    friction: jdouble,
    volume: jdouble,
    restitution: jdouble,
    is_fluid: jboolean,
    dynamic: jboolean,
) -> jint {
    let mut state = get_physics_state_mut();

    let next_index = state.voxel_collider_map.voxel_colliders.len();

    state
        .voxel_collider_map
        .voxel_colliders
        .push(Some(VoxelColliderData {
            collision_boxes: Vec::new(),
            is_fluid: is_fluid > 0,
            friction: friction as Real,
            volume: volume as Real,
            restitution: restitution as Real,
            contact_events: None,
            contact_method: None,
            velocity_settings: None,
            dynamic: dynamic > 0,
        }));

    next_index as jint
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_ryanhcode_sable_physics_impl_rapier_Rapier3D_setVoxelColliderCallback<
    'local,
>(
    mut env: JNIEnv<'static>,
    _class: JClass<'local>,
    index: jint,
    callback: JObject,
    has_velocity_condition: jboolean,
    velocity_threshold: jdouble,
    remove_contacts: jboolean,
) {
    let global_ref = if callback.is_null() {
        None
    } else {
        Some(env.new_global_ref(callback).unwrap())
    };

    let global_method = if let Some(global_ref_value) = &global_ref {
        let class = env.get_object_class(global_ref_value).unwrap();

        let id = SableMethodID(
            env.get_method_id(
                class,
                String::from("onCollision"),
                String::from("(IIIIIIDDDDZ)V"),
            )
            .unwrap(),
        );
        Some(id)
    } else {
        None
    };

    let mut state = get_physics_state_mut();

    if let Some(data) = &mut state.voxel_collider_map.voxel_colliders[index as usize] {
        data.contact_events = global_ref;
        data.contact_method = global_method;

        if has_velocity_condition > 0 {
            data.velocity_settings = Some(VoxelColliderVelocitySettings {
                min_velocity: velocity_threshold as f32,
                remove_contacts: remove_contacts > 0,
            })
        }
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_ryanhcode_sable_physics_impl_rapier_Rapier3D_addVoxelColliderBox<
    'local,
>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    index: jint,
    box_bounds: JDoubleArray<'local>,
) {
    let mut state = get_physics_state_mut();

    let mut bounds: [jdouble; 6] = [0.0, 0.0, 0.0, 0.0, 0.0, 0.0];
    env.get_double_array_region(box_bounds, 0, &mut bounds)
        .unwrap();

    if let Some(data) = &mut state.voxel_collider_map.voxel_colliders[index as usize] {
        data.collision_boxes.push((
            bounds[0] as f32,
            bounds[1] as f32,
            bounds[2] as f32,
            bounds[3] as f32,
            bounds[4] as f32,
            bounds[5] as f32,
        ));
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_ryanhcode_sable_physics_impl_rapier_Rapier3D_clearVoxelColliderBoxes<
    'local,
>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    index: jint,
) {
    let mut state = get_physics_state_mut();

    if let Some(data) = &mut state.voxel_collider_map.voxel_colliders[index as usize] {
        data.collision_boxes.clear()
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_ryanhcode_sable_physics_impl_rapier_Rapier3D_addDynamicColliderBox<
    'local,
>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    handle: jlong,
    x: jint,
    y: jint,
    z: jint,
    min_x: jdouble,
    min_y: jdouble,
    min_z: jdouble,
    max_x: jdouble,
    max_y: jdouble,
    max_z: jdouble,
) {
    with_handle(handle, |scene| {
        let mut sable_data = scene.sable_data.write().unwrap();

        if let Some(chunk) =
            sable_data
                .main_level_chunks
                .get_mut(&pack_section_pos(x >> 4, y >> 4, z >> 4))
        {
            let info = chunk.get_or_insert_dynamic_collider_info_mut(x & 15, y & 15, z & 15);
            info.box_overrides.get_or_insert_with(Vec::new).push((
                min_x as f32,
                min_y as f32,
                min_z as f32,
                max_x as f32,
                max_y as f32,
                max_z as f32,
            ));
        }
    });
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_ryanhcode_sable_physics_impl_rapier_Rapier3D_clearDynamicColliderBoxes<
    'local,
>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    handle: jlong,
    x: jint,
    y: jint,
    z: jint,
) {
    with_handle(handle, |scene| {
        let mut sable_data = scene.sable_data.write().unwrap();
        if let Some(chunk) =
            sable_data
                .main_level_chunks
                .get_mut(&pack_section_pos(x >> 4, y >> 4, z >> 4))
        {
            let remove =
                if let Some(info) = chunk.get_dynamic_collider_info_mut(x & 15, y & 15, z & 15) {
                    info.box_overrides = None;
                    info.moving_surfaces.is_none()
                } else {
                    false
                };
            if remove {
                chunk.remove_dynamic_collider_info(x & 15, y & 15, z & 15);
            }
        }
    });
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_ryanhcode_sable_physics_impl_rapier_Rapier3D_addDynamicColliderMovingSurface<
    'local,
>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    handle: jlong,
    x: jint,
    y: jint,
    z: jint,
    normal_x: jdouble,
    normal_y: jdouble,
    normal_z: jdouble,
    distance: jdouble,
    motion_x: jdouble,
    motion_y: jdouble,
    motion_z: jdouble,
) {
    with_handle(handle, |scene| {
        let mut sable_data = scene.sable_data.write().unwrap();

        if let Some(chunk) =
            sable_data
                .main_level_chunks
                .get_mut(&pack_section_pos(x >> 4, y >> 4, z >> 4))
        {
            let info = chunk.get_or_insert_dynamic_collider_info_mut(x & 15, y & 15, z & 15);
            info.moving_surfaces
                .get_or_insert_with(Vec::new)
                .push(DynamicColliderMovingSurface {
                    normal_x: normal_x as Real,
                    normal_y: normal_y as Real,
                    normal_z: normal_z as Real,
                    distance: distance as Real,
                    motion_x: motion_x as Real,
                    motion_y: motion_y as Real,
                    motion_z: motion_z as Real,
                });
        }
    });
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_ryanhcode_sable_physics_impl_rapier_Rapier3D_clearDynamicColliderMovingSurfaces<
    'local,
>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    handle: jlong,
    x: jint,
    y: jint,
    z: jint,
) {
    with_handle(handle, |scene| {
        let mut sable_data = scene.sable_data.write().unwrap();

        if let Some(chunk) =
            sable_data
                .main_level_chunks
                .get_mut(&pack_section_pos(x >> 4, y >> 4, z >> 4))
        {
            let remove =
                if let Some(info) = chunk.get_dynamic_collider_info_mut(x & 15, y & 15, z & 15) {
                    info.moving_surfaces = None;
                    info.box_overrides.is_none()
                } else {
                    false
                };
            if remove {
                chunk.remove_dynamic_collider_info(x & 15, y & 15, z & 15);
            }
        }
    });
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_ryanhcode_sable_physics_impl_rapier_Rapier3D_clearDynamicColliderInfo<
    'local,
>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    handle: jlong,
    x: jint,
    y: jint,
    z: jint,
) {
    with_handle(handle, |scene| {
        let mut sable_data = scene.sable_data.write().unwrap();

        if let Some(chunk) =
            sable_data
                .main_level_chunks
                .get_mut(&pack_section_pos(x >> 4, y >> 4, z >> 4))
        {
            chunk.remove_dynamic_collider_info(x & 15, y & 15, z & 15);
        }
    });
}
