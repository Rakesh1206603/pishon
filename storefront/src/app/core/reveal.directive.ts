import {
  AfterViewInit, Directive, ElementRef, Input, OnDestroy, inject,
} from '@angular/core';

/**
 * Fades an element up as it scrolls into view. Uses IntersectionObserver so
 * nothing runs on scroll, and reveals immediately if the API is unavailable.
 */
@Directive({ selector: '[reveal]' })
export class RevealDirective implements AfterViewInit, OnDestroy {
  private readonly host = inject(ElementRef<HTMLElement>);
  private observer?: IntersectionObserver;

  /** Stagger, in milliseconds, for items revealed together. */
  @Input() revealDelay = 0;

  ngAfterViewInit(): void {
    const el = this.host.nativeElement as HTMLElement;
    el.style.setProperty('--reveal-delay', `${this.revealDelay}ms`);

    if (!('IntersectionObserver' in window)) {
      el.classList.add('is-visible');
      return;
    }

    this.observer = new IntersectionObserver(entries => {
      for (const entry of entries) {
        if (entry.isIntersecting) {
          el.classList.add('is-visible');
          // One-shot: content should not fade out again on scroll back.
          this.observer?.disconnect();
        }
      }
    }, { threshold: 0.12, rootMargin: '0px 0px -40px 0px' });

    this.observer.observe(el);
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }
}
