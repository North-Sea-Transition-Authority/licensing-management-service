import type { EventsKey } from "ol/events";
import type { Extent } from "ol/extent";
import type { Mock } from "vitest";
import type OlMap from "vue3-openlayers/map/OlMap";
import { render } from "@testing-library/vue";
import Feature from "ol/Feature";
import { unByKey } from "ol/Observable";
import { Fill, Stroke, Style, Text } from "ol/style";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { defineComponent, h } from "vue";
import FeatureLayer from "@/components/baseMap/FeatureLayer.vue";

vi.mock("ol/Observable", () => ({
  unByKey: vi.fn(),
}));

interface VectorLayerProps {
  style?: (feature: { get: (property: string) => string | undefined }) => Style,
  declutter?: boolean,
}

const vectorLayerProps: VectorLayerProps = {};

const OlVectorLayerStub = defineComponent({
  props: {
    style: { type: Function, required: false },
    declutter: { type: Boolean, required: false },
  },
  setup(props, { slots }) {
    vectorLayerProps.style = props.style as VectorLayerProps["style"];
    vectorLayerProps.declutter = props.declutter;
    return () => h("div", { "data-testid": "ol-vector-layer" }, slots.default?.());
  },
});

interface SourceMock {
  clear: Mock,
  addFeatures: Mock,
  changed: Mock,
  getExtent: Mock,
}

let sourceMock: SourceMock;

function createOlSourceVectorStub(extent: Extent) {
  sourceMock = {
    clear: vi.fn(),
    addFeatures: vi.fn(),
    changed: vi.fn(),
    getExtent: vi.fn(() => extent),
  };

  return defineComponent({
    setup(_, { expose }) {
      expose({ source: sourceMock });
      return () => h("div", { "data-testid": "ol-source-vector" });
    },
  });
}

function createOlMapStub(size: Extent | undefined) {
  const fit = vi.fn();
  const listenerKey = { key: "change:size" } as unknown as EventsKey;
  const on = vi.fn().mockReturnValue(listenerKey);
  let currentSize = size;

  const olMap = {
    map: {
      getSize: () => currentSize,
      getView: () => ({ fit }),
      on,
    },
  } as unknown as InstanceType<typeof OlMap>;

  return {
    olMap,
    fit,
    on,
    listenerKey,
    setSize: (newSize: Extent) => {
      currentSize = newSize;
    },
    triggerSizeChange: () => on.mock.calls[0][1](),
  };
}

function renderFeatureLayer(
  olMap: InstanceType<typeof OlMap>,
  extent: Extent,
  selectedFeatureIds: string[] = [],
  refitOnFeaturesChange = true,
  refitOnResize = false,
  describedFeatureId?: string,
  removedFeatureIds?: string[],
) {
  return render(FeatureLayer, {
    props: {
      features: [],
      olMap,
      fillColor: [10, 20, 30],
      strokeColor: [40, 50, 60, 0.75],
      selectedFeatureIds,
      refitOnFeaturesChange,
      refitOnResize,
      describedFeatureId,
      removedFeatureIds,
    },
    global: {
      stubs: {
        "ol-vector-layer": OlVectorLayerStub,
        "ol-source-vector": createOlSourceVectorStub(extent),
      },
    },
  });
}

function feature(featureId: string, featureName: string): Feature {
  const created = new Feature();
  created.set("featureId", featureId);
  created.set("featureName", featureName);
  return created;
}

function label(text: string): Text {
  return new Text({
    text,
    font: "18px \"GDS Transport\"",
    fill: new Fill({ color: "#000" }),
    stroke: new Stroke({ color: "#fff", width: 3 }),
    overflow: true,
  });
}

describe("featureLayer", () => {
  const sourceExtent = [1, 2, 3, 4];
  const expectedFitOptions = { padding: [50, 50, 50, 50] };

  beforeEach(() => {
    vi.mocked(unByKey).mockClear();
  });

  it("populates the source and fits the map when the features change", async () => {
    const { olMap, fit } = createOlMapStub([1280, 1024]);
    const blockA = feature("feature-1", "Block A");

    const { rerender } = renderFeatureLayer(olMap, sourceExtent);
    await rerender({ features: [blockA] });

    expect(sourceMock.clear).toHaveBeenCalled();
    expect(sourceMock.addFeatures).toHaveBeenCalledWith([blockA]);
    expect(vectorLayerProps.declutter).toBe(true);
    expect(fit).toHaveBeenCalledWith(sourceExtent, expectedFitOptions);
  });

  it("styles an unselected feature with the default colours and its map display name", async () => {
    const { olMap } = createOlMapStub([1280, 1024]);

    renderFeatureLayer(olMap, sourceExtent);

    const style = vectorLayerProps.style?.({
      get: property => ({ featureName: "Block A subarea", name: "Block A" } as Record<string, string>)[property],
    });

    expect(style).toEqual(new Style({
      zIndex: 1,
      stroke: new Stroke({ color: [40, 50, 60, 0.75], width: 2 }),
      fill: new Fill({ color: [10, 20, 30, 0.5] }),
      text: label("Block A"),
    }));
  });

  it("labels a feature without a map display name with its feature name", async () => {
    const { olMap } = createOlMapStub([1280, 1024]);

    renderFeatureLayer(olMap, sourceExtent);

    const style = vectorLayerProps.style?.({
      get: property => ({ featureName: "Block A subarea", name: "" } as Record<string, string>)[property],
    });

    expect(style).toEqual(new Style({
      zIndex: 1,
      stroke: new Stroke({ color: [40, 50, 60, 0.75], width: 2 }),
      fill: new Fill({ color: [10, 20, 30, 0.5] }),
      text: label("Block A subarea"),
    }));
  });

  it("styles a selected feature with the highlight colours", async () => {
    const { olMap } = createOlMapStub([1280, 1024]);

    renderFeatureLayer(olMap, sourceExtent, ["feature-1"]);

    const style = vectorLayerProps.style?.({
      get: property => property === "featureId" ? "feature-1" : undefined,
    });

    expect(style).toEqual(new Style({
      zIndex: 1,
      stroke: new Stroke({ color: [212, 53, 28, 1], width: 4 }),
      fill: new Fill({ color: [212, 53, 28, 0.5] }),
      text: label(""),
    }));
  });

  it("styles features other than the described one as an unfilled dashed outline with their name", async () => {
    const { olMap } = createOlMapStub([1280, 1024]);

    renderFeatureLayer(olMap, sourceExtent, [], true, false, "feature-1");

    const style = vectorLayerProps.style?.({
      get: property => ({ featureId: "feature-2", featureName: "Block B" } as Record<string, string>)[property],
    });

    expect(style).toEqual(new Style({
      zIndex: 0,
      stroke: new Stroke({ color: [40, 50, 60, 0.75], width: 2, lineDash: [6, 6] }),
      text: label("Block B"),
    }));
  });

  it("styles the described feature with the default colours above the outlines", async () => {
    const { olMap } = createOlMapStub([1280, 1024]);

    renderFeatureLayer(olMap, sourceExtent, [], true, false, "feature-1");

    const style = vectorLayerProps.style?.({
      get: property => ({ featureId: "feature-1", featureName: "Block A" } as Record<string, string>)[property],
    });

    expect(style).toEqual(new Style({
      zIndex: 1,
      stroke: new Stroke({ color: [40, 50, 60, 0.75], width: 2 }),
      fill: new Fill({ color: [10, 20, 30, 0.5] }),
      text: label("Block A"),
    }));
  });

  it("styles a removed feature as an unfilled red dashed outline without a label below the other features", async () => {
    const { olMap } = createOlMapStub([1280, 1024]);

    renderFeatureLayer(olMap, sourceExtent, [], true, false, undefined, ["feature-1"]);

    const style = vectorLayerProps.style?.({
      get: property => ({ featureId: "feature-1", featureName: "Block A" } as Record<string, string>)[property],
    });

    expect(style).toEqual(new Style({
      zIndex: 0,
      stroke: new Stroke({ color: [212, 53, 28, 1], width: 2, lineDash: [6, 6] }),
    }));
  });

  it("redraws the source when the selected feature ids change", async () => {
    const { olMap } = createOlMapStub([1280, 1024]);

    const { rerender } = renderFeatureLayer(olMap, sourceExtent);
    await rerender({ selectedFeatureIds: ["feature-1"] });

    expect(sourceMock.changed).toHaveBeenCalled();
  });

  it.each([
    { refitOnFeaturesChange: true, expectedFitCount: 2 },
    { refitOnFeaturesChange: false, expectedFitCount: 0 },
  ])("fits the map $expectedFitCount times across two feature changes after the initial fit when refitOnFeaturesChange is $refitOnFeaturesChange", async ({ refitOnFeaturesChange, expectedFitCount }) => {
    const { olMap, fit } = createOlMapStub([1280, 1024]);
    const { rerender } = renderFeatureLayer(olMap, sourceExtent, [], refitOnFeaturesChange);
    await rerender({ features: [feature("feature-1", "Block A")] });
    fit.mockClear();

    await rerender({ features: [feature("feature-2", "Block B")] });
    await rerender({ features: [feature("feature-3", "Block C")] });

    expect(fit).toHaveBeenCalledTimes(expectedFitCount);
  });

  it("fits once the map has a size when refitOnFeaturesChange is false and the features change before the first fit", async () => {
    const { olMap, fit, setSize, triggerSizeChange } = createOlMapStub(undefined);
    const { rerender } = renderFeatureLayer(olMap, sourceExtent, [], false);
    await rerender({ features: [feature("feature-1", "Block A")] });

    setSize([1280, 1024]);
    triggerSizeChange();
    await rerender({ features: [feature("feature-2", "Block B")] });

    expect(fit).toHaveBeenCalledExactlyOnceWith(sourceExtent, expectedFitOptions);
  });

  it.each([
    { refitOnResize: false, expectedFitCount: 1 },
    { refitOnResize: true, expectedFitCount: 2 },
  ])("defers the fit until the map has a size and fits $expectedFitCount times across two size changes when refitOnResize is $refitOnResize", async ({ refitOnResize, expectedFitCount }) => {
    const { olMap, fit, on, setSize, triggerSizeChange } = createOlMapStub(undefined);

    const { rerender } = renderFeatureLayer(olMap, sourceExtent, [], true, refitOnResize);
    await rerender({ features: [feature("feature-1", "Block A")] });

    expect(on).toHaveBeenCalledExactlyOnceWith("change:size", expect.any(Function));
    expect(fit).not.toHaveBeenCalled();

    setSize([1280, 1024]);
    triggerSizeChange();

    expect(fit).toHaveBeenCalledExactlyOnceWith(sourceExtent, expectedFitOptions);

    setSize([640, 640]);
    triggerSizeChange();

    expect(fit).toHaveBeenCalledTimes(expectedFitCount);
  });

  it.each([
    { newSize: [640, 640], expectedFitCount: 1 },
    { newSize: [0, 0], expectedFitCount: 0 },
  ])("fits the map $expectedFitCount times when resized to $newSize after the first fit and refitOnResize is true", async ({ newSize, expectedFitCount }) => {
    const { olMap, fit, setSize, triggerSizeChange } = createOlMapStub([1280, 1024]);
    const { rerender } = renderFeatureLayer(olMap, sourceExtent, [], true, true);
    await rerender({ features: [feature("feature-1", "Block A")] });
    fit.mockClear();

    setSize(newSize);
    triggerSizeChange();

    expect(fit).toHaveBeenCalledTimes(expectedFitCount);
  });

  it("does not fit while the map size is still zero", async () => {
    const { olMap, fit, on, setSize, triggerSizeChange } = createOlMapStub([0, 0]);

    const { rerender } = renderFeatureLayer(olMap, sourceExtent);
    await rerender({ features: [feature("feature-1", "Block A")] });

    expect(on).toHaveBeenCalledWith("change:size", expect.any(Function));

    triggerSizeChange();

    expect(fit).not.toHaveBeenCalled();

    setSize([1280, 1024]);
    triggerSizeChange();

    expect(fit).toHaveBeenCalledExactlyOnceWith(sourceExtent, expectedFitOptions);
  });

  it("does not fit when the features have an empty extent", async () => {
    const { olMap, fit, on } = createOlMapStub(undefined);

    const { rerender } = renderFeatureLayer(olMap, [Infinity, Infinity, -Infinity, -Infinity]);
    await rerender({ features: [feature("feature-1", "Block A")] });

    expect(fit).not.toHaveBeenCalled();
    expect(on).not.toHaveBeenCalled();
  });

  it("removes the size listener when unmounted", async () => {
    const { olMap, on, listenerKey } = createOlMapStub(undefined);

    const { rerender, unmount } = renderFeatureLayer(olMap, sourceExtent);
    await rerender({ features: [feature("feature-1", "Block A")] });

    expect(on).toHaveBeenCalledWith("change:size", expect.any(Function));

    unmount();

    expect(unByKey).toHaveBeenCalledExactlyOnceWith(listenerKey);
  });
});
