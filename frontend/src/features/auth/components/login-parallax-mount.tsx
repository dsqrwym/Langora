"use client"

import {useEffect} from "react";
import {LOGIN_PHOTO_VISIBLE_MEDIA} from "@/features/auth/login-photo-script";

export function LoginParallaxMount(){
    useEffect(() => {
        /* defineImgAutoParallax 是幂等的，重复 import 命中模块缓存，不会重复注册 */
        const load = () => {
            void import("img-auto-parallax/define");
        };

        const wide = window.matchMedia(LOGIN_PHOTO_VISIBLE_MEDIA);

        // figure lg:block
        if (wide.matches) {
            load();
            return;
        }

        const onChange = (event: MediaQueryListEvent) => {
            if (!event.matches) return;
            load();
            wide.removeEventListener("change", onChange);
        };

        wide.addEventListener("change", onChange);

        return () => wide.removeEventListener("change", onChange);
    }, []);

    return null;
}
