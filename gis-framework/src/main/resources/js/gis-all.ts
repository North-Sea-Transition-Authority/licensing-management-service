import {createApp} from "vue";
import OpenLayersMap from "vue3-openlayers";
import TextualDescription from "./components/textualDescription/TextualDescription.vue";
import MergePage from "./pages/MergePage.vue";
import SplitByCoordinateEntryPage from "./pages/SplitByCoordinateEntryPage.vue";
import MapActionsPage from "./pages/MapActionsPage.vue";
import SplitByPointAndClickPage from "./pages/SplitByPointAndClickPage.vue";
import MapWithTextualDescription from "./components/textualDescription/MapWithTextualDescription.vue";
import "ol/ol.css";
import "vue3-openlayers/vue3-openlayers.css";

for (const element of document.querySelectorAll<HTMLElement>("[data-gis-component='gis-textual-description']")) {
  createApp(TextualDescription, {
    textualDescriptionUrl: element.dataset.gisTextualDescriptionUrl,
  })
    .mount(element);
}

for (const element of document.querySelectorAll<HTMLElement>("[data-gis-component='gis-map-with-textual-description']")) {
  createApp(MapWithTextualDescription, {
    layout: element.dataset.gisLayout === "vertical" ? "vertical" : "horizontal",
    featuresUrl: element.dataset.gisFeaturesUrl,
    outlineNodesUrl: element.dataset.gisOutlineNodesUrl,
    textualDescriptionUrl: element.dataset.gisTextualDescriptionUrl,
    srsWkid: Number(element.dataset.gisSrsWkid),
    includeNstaQuadrants: element.dataset.gisIncludeNstaQuadrants === "true",
    includeNstaBlocks: element.dataset.gisIncludeNstaBlocks === "true",
    selectionInputName: element.dataset.gisSelectionInputName,
    describedFeatureId: element.dataset.gisDescribedFeatureId,
    removedFeatureIds: element.dataset.gisRemovedFeatureIds?.split(","),
    toggle: element.dataset.gisToggle === "true",
  })
    .use(OpenLayersMap)
    .mount(element);
}

for (const element of document.querySelectorAll<HTMLElement>("[data-gis-component='gis-split-by-coordinate-entry']")) {
  createApp(SplitByCoordinateEntryPage, {
    commandJourneyId: element.dataset.gisCommandJourneyId,
    srsWkid: Number(element.dataset.gisSrsWkid),
    coordinatePrecision: element.dataset.gisPrecision !== undefined ? Number(element.dataset.gisPrecision) : undefined,
    featuresBaseUrl: element.dataset.gisFeaturesBaseUrl,
    outlineNodesBaseUrl: element.dataset.gisOutlineNodesBaseUrl,
    splitUrl: element.dataset.gisSplitUrl,
    baseUrl: element.dataset.gisBaseUrl,
    textualDescriptionUrl: element.dataset.gisTextualDescriptionUrl,
    csrfHeaderName: element.dataset.gisCsrfHeaderName,
    csrfToken: element.dataset.gisCsrfToken,
    includeNstaQuadrants: element.dataset.gisIncludeNstaQuadrants === "true",
    includeNstaBlocks: element.dataset.gisIncludeNstaBlocks === "true",
  })
    .use(OpenLayersMap)
    .mount(element);
}

for (const element of document.querySelectorAll<HTMLElement>("[data-gis-component='gis-merge']")) {
  createApp(MergePage, {
    commandJourneyId: element.dataset.gisCommandJourneyId,
    srsWkid: Number(element.dataset.gisSrsWkid),
    featuresBaseUrl: element.dataset.gisFeaturesBaseUrl,
    outlineNodesBaseUrl: element.dataset.gisOutlineNodesBaseUrl,
    mergeUrl: element.dataset.gisMergeUrl,
    baseUrl: element.dataset.gisBaseUrl,
    textualDescriptionUrl: element.dataset.gisTextualDescriptionUrl,
    csrfHeaderName: element.dataset.gisCsrfHeaderName,
    csrfToken: element.dataset.gisCsrfToken,
    includeNstaQuadrants: element.dataset.gisIncludeNstaQuadrants === "true",
    includeNstaBlocks: element.dataset.gisIncludeNstaBlocks === "true",
  })
    .use(OpenLayersMap)
    .mount(element);
}

for (const element of document.querySelectorAll<HTMLElement>("[data-gis-component='gis-split-by-point-and-click']")) {
  createApp(SplitByPointAndClickPage, {
    commandJourneyId: element.dataset.gisCommandJourneyId,
    srsWkid: Number(element.dataset.gisSrsWkid),
    featuresBaseUrl: element.dataset.gisFeaturesBaseUrl,
    outlineNodesBaseUrl: element.dataset.gisOutlineNodesBaseUrl,
    splitUrl: element.dataset.gisSplitUrl,
    baseUrl: element.dataset.gisBaseUrl,
    textualDescriptionUrl: element.dataset.gisTextualDescriptionUrl,
    csrfHeaderName: element.dataset.gisCsrfHeaderName,
    csrfToken: element.dataset.gisCsrfToken,
    includeNstaQuadrants: element.dataset.gisIncludeNstaQuadrants === "true",
    includeNstaBlocks: element.dataset.gisIncludeNstaBlocks === "true",
  })
    .use(OpenLayersMap)
    .mount(element);
}

for (const element of document.querySelectorAll<HTMLElement>("[data-gis-component='gis-map-actions']")) {
  createApp(MapActionsPage, {
    commandJourneyId: element.dataset.gisCommandJourneyId,
    srsWkid: Number(element.dataset.gisSrsWkid),
    featuresBaseUrl: element.dataset.gisFeaturesBaseUrl,
    outlineNodesBaseUrl: element.dataset.gisOutlineNodesBaseUrl,
    textualDescriptionUrl: element.dataset.gisTextualDescriptionUrl,
    baseUrl: element.dataset.gisBaseUrl,
    csrfHeaderName: element.dataset.gisCsrfHeaderName,
    csrfToken: element.dataset.gisCsrfToken,
    includeNstaQuadrants: element.dataset.gisIncludeNstaQuadrants === "true",
    includeNstaBlocks: element.dataset.gisIncludeNstaBlocks === "true",
  }).use(OpenLayersMap).mount(element);
}
