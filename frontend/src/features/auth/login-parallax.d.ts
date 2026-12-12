/** node_modules/img-auto-parallax/dist/element-BqSrESR2.d.mts */
import type {DetailedHTMLProps} from "react";
import type {
    ParallaxFocusBlurOn,
    ParallaxIdle,
    ParallaxLayer,
    ParallaxMultiplier,
    ParallaxRendererOption,
    ParallaxTrigger,
    ParallaxTriggerTarget,
    ParallaxView,
} from "img-auto-parallax";

declare module "react" {
    namespace JSX {
        interface IntrinsicElements {
            "img-auto-parallax": DetailedHTMLProps<ImgHTMLAttributes<HTMLElement>, HTMLElement> & {
                "src-depth"?: string;
                strength?: number | string;
                smoothing?: number | string;
                resolution?: number | string;
                "focus-depth"?: number | string;
                "focus-blur"?: number | string;
                "focus-blur-on"?: ParallaxFocusBlurOn;
                trigger?: ParallaxTrigger;
                "trigger-target"?: ParallaxTriggerTarget;
                "trigger-hover-target"?: ParallaxTriggerTarget;
                "trigger-scroll-target"?: ParallaxTriggerTarget;
                multiplier?: ParallaxMultiplier;
                idle?: ParallaxIdle;
                view?: ParallaxView;
                layer?: ParallaxLayer;
                cutoff?: number | string;
                renderer?: ParallaxRendererOption;
                disabled?: boolean | "";
                "cache-model"?: string;
                "cache-depth-map"?: string;
            };
        }
    }
}
