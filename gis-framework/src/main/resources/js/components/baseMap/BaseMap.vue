<template>
  <ol-map
    ref="mapRef"
    :style="mapStyle"
    tabindex="0"
    aria-label="A map displaying TODO: EPGF-78 insert displayed shape names here"
  >
    <ol-view :center="[0, 0]" :zoom="2" :max-zoom="15"/>
    <ol-tile-layer>
      <ol-source-osm/>
    </ol-tile-layer>
    <nsta-quadrant-layer v-if="mapRef && includeNstaQuadrants" :ol-map="mapRef"/>
    <nsta-block-layer v-if="mapRef && includeNstaBlocks" :ol-map="mapRef"/>
    <snap-points-layer
      v-if="mapRef && includeSnapPoints"
      :ol-map="mapRef"
      :srs-wkid="srsWkid"
      @hovered-point-change="hoveredSnapPoint = $event"
    />
    <draw-line-layer
      v-if="mapRef && includeDrawLine"
      ref="drawLineLayerRef"
      :ol-map="mapRef"
      :hovered-snap-point="hoveredSnapPoint"
      :require-orthogonal="true"
      :points="selectedPoints"
      :refresh-counter="refreshCounter"
      @update:points="emit('update:points', $event)"
    />
    <feature-layer
      v-if="mapRef"
      :features="features"
      :ol-map="mapRef"
      :selected-feature-ids="selectedFeatureIds"
      :described-feature-id="describedFeatureId"
      :removed-feature-ids="removedFeatureIds"
      :refit-on-features-change="refitOnFeaturesChange"
      :refit-on-resize="refitOnResize"
    />
    <node-numbering-layer :outline-nodes="outlineNodes"/>
  </ol-map>
</template>

<script setup lang="ts">
import type Feature from "ol/Feature";
import type { Geometry } from "ol/geom";
import type OlMap from "vue3-openlayers/map/OlMap";
import type { SupportedWkid } from "@/coordinate-system-utils";
import type { LinePoint, SnapPoint } from "@/grid-utils";
import { useGeographic } from "ol/proj";
import { computed, CSSProperties, ref } from "vue";
import { JsonFeatureOutlineNodes } from "@/api/features.api";
import DrawLineLayer from "./DrawLineLayer.vue";
import FeatureLayer from "./FeatureLayer.vue";
import NodeNumberingLayer from "./NodeNumberingLayer.vue";
import NstaBlockLayer from "./NstaBlockLayer.vue";
import NstaQuadrantLayer from "./NstaQuadrantLayer.vue";
import SnapPointsLayer from "./SnapPointsLayer.vue";

interface BaseMapProps {
  includeNstaQuadrants?: boolean,
  includeNstaBlocks?: boolean,
  features: Feature<Geometry>[],
  outlineNodes: JsonFeatureOutlineNodes[],
  srsWkid: SupportedWkid,
  includeSnapPoints?: boolean,
  includeDrawLine?: boolean,
  selectedPoints?: LinePoint[],
  // Increment to trigger the map to render the features again
  refreshCounter?: number,
  // Optional override for the map's inline style. When omitted the map uses its default sizing;
  // wrappers can pass e.g. a full-height style to make the map fill a fixed-aspect container.
  mapStyleOverride?: CSSProperties,
  selectedFeatureIds?: string[],
  describedFeatureId?: string,
  removedFeatureIds?: string[],
  refitOnFeaturesChange?: boolean,
  // Fit the map to the features again whenever the map is resized
  refitOnResize?: boolean,
}

const props = withDefaults(defineProps<BaseMapProps>(), {
  includeNstaQuadrants: true,
  includeNstaBlocks: true,
  includeSnapPoints: true,
  includeDrawLine: true,
});

const emit = defineEmits<{
  "update:points": [points: SnapPoint[]],
}>();

// Allow openLayers to receive features in WGS84
useGeographic();
const mapRef = ref<InstanceType<typeof OlMap> | null>(null);
const hoveredSnapPoint = ref<SnapPoint | undefined>(undefined);
const drawLineLayerRef = ref<InstanceType<typeof DrawLineLayer> | null>(null);

// The draw line layer owns the clicked points, so removal has to be delegated to it rather than done in a parent's copy
function removeLastPoint(): void {
  drawLineLayerRef.value?.removeLastPoint();
}

const mapStyle = computed<CSSProperties>(() => props.mapStyleOverride ?? ({
  width: "100%",
  maxWidth: "1000px",
  height: "clamp(18.75rem, 60vh, 31.25rem)",
  display: "block",
}));

defineExpose({ removeLastPoint });
</script>
