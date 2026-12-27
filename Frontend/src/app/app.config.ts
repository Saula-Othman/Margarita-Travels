import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import {
  ActivatedRouteSnapshot,
  provideRouter,
  withComponentInputBinding,
  withInMemoryScrolling,
  withViewTransitions,
} from '@angular/router';
import { routes } from './app.routes';
import { authInterceptor } from './core/api/api';

/** Address of a page without its filters. */
function pageOf(route: ActivatedRouteSnapshot): string {
  while (route.firstChild) route = route.firstChild;
  return route.pathFromRoot.flatMap((r) => r.url.map(String)).join('/');
}

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideHttpClient(withInterceptors([authInterceptor])),
    provideRouter(
      routes,
      // /offers/:id arrives in the page as input id()
      withComponentInputBinding(),
      withInMemoryScrolling({ scrollPositionRestoration: 'enabled', anchorScrolling: 'enabled' }),
      // the picture of a card grows into the picture of the page: see styles/_motion.scss
      withViewTransitions({
        skipInitialTransition: true,
        // new filters on the same page are not a new page
        onViewTransitionCreated: ({ transition, from, to }) => {
          if (pageOf(from) === pageOf(to)) transition.skipTransition();
        },
      }),
    ),
  ],
};
