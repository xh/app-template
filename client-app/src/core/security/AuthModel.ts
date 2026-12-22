import {CallContextLike, HoistAuthModel, IdentityInfo, XH} from '@xh/hoist/core';

/**
 * Coordinates login. The template supports only a local password login, which the server turns on.
 *
 * To add an OAuth provider, create an `AuthZeroClient` or `MsalClient` from `@xh/hoist/security`
 * here, and send its token to the server for validation in `AuthenticationService`.
 */
export class AuthModel extends HoistAuthModel {
    override async completeAuthAsync(ctx?: CallContextLike): Promise<IdentityInfo> {
        const {usePasswordLogin} = await this.loadConfigAsync(ctx);
        XH.appSpec.enableLoginForm = usePasswordLogin;
        return super.completeAuthAsync(ctx);
    }
}
